package br.com.autodoc.api.application.service;

import br.com.autodoc.api.adapters.in.service.UsuarioService;
import br.com.autodoc.api.adapters.in.web.dto.UsuarioDTO;
import br.com.autodoc.api.adapters.in.web.mapper.UsuarioDTOMapper;
import br.com.autodoc.api.application.domain.Pagina;
import br.com.autodoc.api.application.domain.Perfil;
import br.com.autodoc.api.application.domain.Tenant;
import br.com.autodoc.api.application.domain.Usuario;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.CriptografiaSenhaPort;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;
import br.com.autodoc.api.application.ports.out.UsuarioRepositoryPort;

public class UsuarioServiceImpl implements UsuarioService {

    private final UsuarioRepositoryPort usuarioRepositoryPort;
    private final TenantRepositoryPort tenantRepositoryPort;
    private final CriptografiaSenhaPort criptografiaSenhaPort;
    private final UsuarioDTOMapper usuarioDTOMapper;

    public UsuarioServiceImpl(UsuarioRepositoryPort usuarioRepositoryPort, TenantRepositoryPort tenantRepositoryPort, CriptografiaSenhaPort criptografiaSenhaPort, UsuarioDTOMapper usuarioDTOMapper) {
        this.usuarioRepositoryPort = usuarioRepositoryPort;
        this.tenantRepositoryPort = tenantRepositoryPort;
        this.criptografiaSenhaPort = criptografiaSenhaPort;
        this.usuarioDTOMapper = usuarioDTOMapper;
    }

    @Override
    public UsuarioDTO cadastrar(UsuarioDTO usuario, Long tenantId) {

        validaEmpresaAtiva(tenantId);

        Usuario usuarioDomain = usuarioDTOMapper.toDomain(usuario);
        validarPerfilPermitido(usuarioDomain.getPerfil());

        if(usuarioRepositoryPort.existeEmail(usuarioDomain.getEmail())){
            throw new RegraNegocioException("Já existe um usuário cadastrado com o e-mail informado.");
        }

        usuarioDomain.setTenantId(tenantId);
        usuarioDomain.setSenha(criptografiaSenhaPort.criptografar(usuarioDomain.getSenha()));
        Usuario usuarioSalvo = usuarioRepositoryPort.salvar(usuarioDomain);

        return usuarioDTOMapper.toDto(usuarioSalvo);
    }

    @Override
    public Pagina<UsuarioDTO> listar(Long tenantId, Integer pagina, Integer tamanho) {
        Pagina<Usuario> resultado = usuarioRepositoryPort.listar(tenantId, pagina, tamanho);

        return new Pagina<>(
                resultado
                        .itens()
                        .stream()
                        .map(usuarioDTOMapper::toDto)
                        .toList(),
                resultado.pagina(),
                resultado.tamanho(),
                resultado.total()
        );
    }

    // O SUPER_ADMIN vê todas as empresas. Se este cadastro o aceitasse, o administrador de uma empresa
    // poderia dar esse poder a si mesmo. O primeiro nasce na subida da API (DadosIniciaisDev e PrimeiroAcessoProd)
    private void validarPerfilPermitido(Perfil perfil) {
        if (perfil == Perfil.SUPER_ADMIN) {
            throw new RegraNegocioException("O perfil SUPER_ADMIN não pode ser dado pelo cadastro de usuários.");
        }
    }

    private void validaEmpresaAtiva(Long tenantId) {
        Tenant tenant = tenantRepositoryPort.buscarPorId(tenantId)
                .orElseThrow(() -> new RegraNegocioException("Empresa não encontrada."));

        tenant.validarAtivo();
    }
}
