package br.com.autodoc.api.application.service;

import br.com.autodoc.api.adapters.in.service.AutenticacaoService;
import br.com.autodoc.api.adapters.in.web.dto.EmpresaResumoDTO;
import br.com.autodoc.api.adapters.in.web.dto.LoginDTO;
import br.com.autodoc.api.adapters.in.web.dto.TokenDTO;
import br.com.autodoc.api.adapters.in.web.dto.UsuarioLogadoDTO;
import br.com.autodoc.api.application.domain.Tenant;
import br.com.autodoc.api.application.domain.Usuario;
import br.com.autodoc.api.application.domain.exceptions.CredenciaisInvalidasException;
import br.com.autodoc.api.application.domain.exceptions.RecursoNaoEncontradoException;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.CriptografiaSenhaPort;
import br.com.autodoc.api.application.ports.out.GeradorTokenPort;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;
import br.com.autodoc.api.application.ports.out.UsuarioRepositoryPort;

public class AutenticacaoServiceImpl implements AutenticacaoService {

    private final UsuarioRepositoryPort usuarioRepositoryPort;
    private final TenantRepositoryPort tenantRepositoryPort;
    private final CriptografiaSenhaPort criptografiaSenhaPort;
    private final GeradorTokenPort geradorTokenPort;

    public AutenticacaoServiceImpl(UsuarioRepositoryPort usuarioRepositoryPort, TenantRepositoryPort tenantRepositoryPort,
                                   CriptografiaSenhaPort criptografiaSenhaPort, GeradorTokenPort geradorTokenPort) {
        this.usuarioRepositoryPort = usuarioRepositoryPort;
        this.tenantRepositoryPort = tenantRepositoryPort;
        this.criptografiaSenhaPort = criptografiaSenhaPort;
        this.geradorTokenPort = geradorTokenPort;
    }

    @Override
    public TokenDTO autenticar(LoginDTO loginDTO) {
        Usuario usuario = usuarioRepositoryPort.buscarPorEmail(loginDTO.email())
                .orElseThrow(CredenciaisInvalidasException::new);

        if (!criptografiaSenhaPort.confere(loginDTO.senha(), usuario.getSenha())) {
            throw new CredenciaisInvalidasException();
        }

        validaEmpresaAtiva(usuario.getTenantId());

        return new TokenDTO(geradorTokenPort.gerar(usuario));
    }

    @Override
    public UsuarioLogadoDTO usuarioLogado(Long usuarioId, Long tenantId) {
        Usuario usuario = usuarioRepositoryPort.buscarPorId(usuarioId)
                // A empresa do token tem que ser a do usuário. Um token adulterado não passaria da assinatura,
                // mas a conferência deixa a regra explícita
                .filter(usuarioEncontrado -> usuarioEncontrado.getTenantId().equals(tenantId))
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
        Tenant empresa = tenantRepositoryPort.buscarPorId(tenantId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Empresa não encontrada."));

        return new UsuarioLogadoDTO(usuario.getId(), usuario.getNome(), usuario.getEmail(), usuario.getPerfil(),
                new EmpresaResumoDTO(empresa.getId(), empresa.getNomeFantasia()));
    }

    private void validaEmpresaAtiva(Long tenantId) {
        Tenant tenant = tenantRepositoryPort.buscarPorId(tenantId)
                .orElseThrow(() -> new RegraNegocioException("Empresa não encontrada."));
        tenant.validarAtivo();
    }
}
