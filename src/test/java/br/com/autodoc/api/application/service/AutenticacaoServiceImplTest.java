package br.com.autodoc.api.application.service;

import br.com.autodoc.api.adapters.in.web.dto.LoginDTO;
import br.com.autodoc.api.adapters.in.web.dto.TokenDTO;
import br.com.autodoc.api.adapters.in.web.dto.UsuarioLogadoDTO;
import br.com.autodoc.api.application.domain.Perfil;
import br.com.autodoc.api.application.domain.Tenant;
import br.com.autodoc.api.application.domain.Usuario;
import br.com.autodoc.api.application.domain.exceptions.CredenciaisInvalidasException;
import br.com.autodoc.api.application.domain.exceptions.RecursoNaoEncontradoException;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.CriptografiaSenhaPort;
import br.com.autodoc.api.application.ports.out.GeradorTokenPort;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;
import br.com.autodoc.api.application.ports.out.UsuarioRepositoryPort;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class AutenticacaoServiceImplTest {

    UsuarioRepositoryPort usuarioRepositoryPort = mock(UsuarioRepositoryPort.class);
    TenantRepositoryPort tenantRepositoryPort = mock(TenantRepositoryPort.class);
    CriptografiaSenhaPort criptografiaSenhaPort = mock(CriptografiaSenhaPort.class);
    GeradorTokenPort geradorTokenPort = mock(GeradorTokenPort.class);
    AutenticacaoServiceImpl service = new AutenticacaoServiceImpl(usuarioRepositoryPort, tenantRepositoryPort,
            criptografiaSenhaPort, geradorTokenPort);

    @Test
    void loginComSenhaCertaDevolveOToken() {
        Usuario usuario = usuario();
        when(usuarioRepositoryPort.buscarPorEmail("ana@teste.com")).thenReturn(Optional.of(usuario));
        when(criptografiaSenhaPort.confere("Senha@123", "hash-da-senha")).thenReturn(true);
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenant(true)));
        when(geradorTokenPort.gerar(usuario)).thenReturn("token-gerado");

        TokenDTO resultado = service.autenticar(new LoginDTO("ana@teste.com", "Senha@123"));

        assertEquals("token-gerado", resultado.token());
    }

    @Test
    void emailInexistenteDevolveCredenciaisInvalidas() {
        when(usuarioRepositoryPort.buscarPorEmail("ninguem@teste.com")).thenReturn(Optional.empty());

        CredenciaisInvalidasException exception = assertThrows(CredenciaisInvalidasException.class,
                () -> service.autenticar(new LoginDTO("ninguem@teste.com", "Senha@123")));

        assertEquals("E-mail ou senha inválidos", exception.getMessage());
        verifyNoInteractions(geradorTokenPort);
    }

    @Test
    void senhaErradaDevolveAMesmaMensagemDoEmailInexistente() {
        when(usuarioRepositoryPort.buscarPorEmail("ana@teste.com")).thenReturn(Optional.of(usuario()));
        when(criptografiaSenhaPort.confere("errada", "hash-da-senha")).thenReturn(false);

        CredenciaisInvalidasException exception = assertThrows(CredenciaisInvalidasException.class,
                () -> service.autenticar(new LoginDTO("ana@teste.com", "errada")));

        // a mesma mensagem: ninguém descobre se o e-mail existe
        assertEquals("E-mail ou senha inválidos", exception.getMessage());
        verifyNoInteractions(geradorTokenPort);
    }

    @Test
    void usuarioDeEmpresaInativaNaoConsegueLogar() {
        when(usuarioRepositoryPort.buscarPorEmail("ana@teste.com")).thenReturn(Optional.of(usuario()));
        when(criptografiaSenhaPort.confere("Senha@123", "hash-da-senha")).thenReturn(true);
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenant(false)));

        assertThrows(RegraNegocioException.class,
                () -> service.autenticar(new LoginDTO("ana@teste.com", "Senha@123")));

        verifyNoInteractions(geradorTokenPort);
    }

    @Test
    void usuarioLogadoDevolveONomeEAEmpresa() {
        when(usuarioRepositoryPort.buscarPorId(15L)).thenReturn(Optional.of(usuario()));
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenant(true)));

        UsuarioLogadoDTO resultado = service.usuarioLogado(15L, 1L);

        assertEquals("Ana", resultado.nome());
        assertEquals("ana@teste.com", resultado.email());
        assertEquals(Perfil.OPERADOR, resultado.perfil());
        assertEquals(1L, resultado.empresa().id());
        assertEquals("Empresa Teste", resultado.empresa().nomeFantasia());
    }

    @Test
    void usuarioDeOutraEmpresaNaoEEncontrado() {
        // o usuário 15 é da empresa 1, mas o token diz empresa 2
        when(usuarioRepositoryPort.buscarPorId(15L)).thenReturn(Optional.of(usuario()));

        assertThrows(RecursoNaoEncontradoException.class, () -> service.usuarioLogado(15L, 2L));

        verifyNoInteractions(tenantRepositoryPort);
    }

    @Test
    void usuarioQueNaoExisteMaisNaoEEncontrado() {
        when(usuarioRepositoryPort.buscarPorId(15L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.usuarioLogado(15L, 1L));
    }

    // ---------- helpers ----------

    private Usuario usuario() {
        return new Usuario(15L, "Ana", "ana@teste.com", "hash-da-senha", Perfil.OPERADOR, 1L);
    }

    private Tenant tenant(boolean ativo) {
        return new Tenant(1L, "Empresa Teste", "11222333000181", ativo);
    }
}
