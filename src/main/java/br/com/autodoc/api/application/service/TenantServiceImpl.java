package br.com.autodoc.api.application.service;

import br.com.autodoc.api.adapters.in.service.TenantService;
import br.com.autodoc.api.adapters.in.web.dto.AdministradorDTO;
import br.com.autodoc.api.adapters.in.web.dto.CadastroEmpresaDTO;
import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;
import br.com.autodoc.api.adapters.in.web.mapper.TenantDTOMapper;
import br.com.autodoc.api.application.domain.Pagina;
import br.com.autodoc.api.application.domain.Perfil;
import br.com.autodoc.api.application.domain.Tenant;
import br.com.autodoc.api.application.domain.Usuario;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.CriptografiaSenhaPort;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;
import br.com.autodoc.api.application.ports.out.UsuarioRepositoryPort;

public class TenantServiceImpl implements TenantService {

    private final TenantRepositoryPort tenantRepositoryPort;
    private final UsuarioRepositoryPort usuarioRepositoryPort;
    private final CriptografiaSenhaPort criptografiaSenhaPort;
    private final TenantDTOMapper tenantDTOMapper;

    public TenantServiceImpl(TenantRepositoryPort tenantRepositoryPort, UsuarioRepositoryPort usuarioRepositoryPort,
                             CriptografiaSenhaPort criptografiaSenhaPort, TenantDTOMapper tenantDTOMapper) {
        this.tenantRepositoryPort = tenantRepositoryPort;
        this.usuarioRepositoryPort = usuarioRepositoryPort;
        this.criptografiaSenhaPort = criptografiaSenhaPort;
        this.tenantDTOMapper = tenantDTOMapper;
    }

    @Override
    public TenantDTO cadastrar(TenantDTO tenantDTO) {
        // Primeiro mapeia: o domínio tira a pontuação do CNPJ. Conferir antes deixava passar
        // "11.444.777/0001-61" repetido, e quem recusava era o banco (409 em vez de 422).
        Tenant tenant = tenantDTOMapper.toDomain(tenantDTO);
        validarCnpj(tenant.getCnpj());

        Tenant tenantSalvo = tenantRepositoryPort.salvar(tenant);
        return tenantDTOMapper.toDto(tenantSalvo);
    }

    @Override
    public CadastroEmpresaDTO cadastrarComAdministrador(CadastroEmpresaDTO cadastro) {
        AdministradorDTO administrador = cadastro.getAdministrador();

        // As duas conferências vêm antes de salvar qualquer coisa: a mensagem certa, e nada pela metade
        validarCnpj(tenantDTOMapper.toDomain(cadastro.getEmpresa()).getCnpj());
        if (usuarioRepositoryPort.existeEmail(administrador.getEmail())) {
            throw new RegraNegocioException("Já existe um usuário cadastrado com o e-mail informado.");
        }

        TenantDTO empresa = cadastrar(cadastro.getEmpresa());

        Usuario admin = new Usuario(null, administrador.getNome(), administrador.getEmail(),
                criptografiaSenhaPort.criptografar(administrador.getSenha()), Perfil.ADMIN, empresa.getId());
        Usuario adminSalvo = usuarioRepositoryPort.salvar(admin);

        AdministradorDTO resposta = new AdministradorDTO();
        resposta.setId(adminSalvo.getId());
        resposta.setNome(adminSalvo.getNome());
        resposta.setEmail(adminSalvo.getEmail());
        return new CadastroEmpresaDTO(empresa, resposta);
    }

    @Override
    public Pagina<TenantDTO> listar(Integer pagina, Integer tamanho) {
        Pagina<Tenant> resultado = tenantRepositoryPort.listar(pagina, tamanho);

        return new Pagina<>(
                resultado
                        .itens()
                        .stream()
                        .map(tenantDTOMapper::toDto)
                        .toList(),
                resultado.pagina(),
                resultado.tamanho(),
                resultado.total()
        );
    }

    private void validarCnpj(String cnpj) {
        if (tenantRepositoryPort.existeCnpj(cnpj)) {
            throw new RegraNegocioException("Já existe um CNPJ cadastrado");
        }
    }
}
