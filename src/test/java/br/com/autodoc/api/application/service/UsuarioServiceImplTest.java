package br.com.autodoc.api.application.service;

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
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class UsuarioServiceImplTest {

    UsuarioRepositoryPort usuarioRepositoryPort = mock(UsuarioRepositoryPort.class);
    TenantRepositoryPort tenantRepositoryPort = mock(TenantRepositoryPort.class);
    CriptografiaSenhaPort criptografiaSenhaPort = mock(CriptografiaSenhaPort.class);
    UsuarioServiceImpl service = new UsuarioServiceImpl(usuarioRepositoryPort, tenantRepositoryPort,
            criptografiaSenhaPort, Mappers.getMapper(UsuarioDTOMapper.class));

    @Test
    void cadastraUsuarioComSenhaCriptografadaENaDevolveASenha() {
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        when(usuarioRepositoryPort.existeEmail("ana@teste.com")).thenReturn(false);
        when(criptografiaSenhaPort.criptografar("Senha@123")).thenReturn("hash-da-senha");
        // o mock devolve o mesmo usuário que recebeu, como se o banco tivesse salvo
        when(usuarioRepositoryPort.salvar(any(Usuario.class))).thenAnswer(chamada -> chamada.getArgument(0));

        UsuarioDTO resultado = service.cadastrar(dto("ana@teste.com"), 1L);

        assertEquals("ana@teste.com", resultado.getEmail());
        assertNull(resultado.getSenha());                    // a resposta nunca devolve a senha

        ArgumentCaptor<Usuario> salvo = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepositoryPort).salvar(salvo.capture());
        assertEquals("hash-da-senha", salvo.getValue().getSenha());   // no banco vai a senha criptografada
        assertEquals(1L, salvo.getValue().getTenantId());              // e o tenant de quem chamou
    }

    @Test
    void naoCadastraEmailRepetido() {
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        when(usuarioRepositoryPort.existeEmail("ana@teste.com")).thenReturn(true);

        assertThrows(RegraNegocioException.class, () -> service.cadastrar(dto("ana@teste.com"), 1L));

        verify(usuarioRepositoryPort, never()).salvar(any());
        verifyNoInteractions(criptografiaSenhaPort);          // nem chegou a criptografar a senha
    }

    @Test
    void naoCadastraSuperAdmin() {
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        UsuarioDTO superAdmin = dto("ana@teste.com");
        superAdmin.setPerfil(Perfil.SUPER_ADMIN);

        assertThrows(RegraNegocioException.class, () -> service.cadastrar(superAdmin, 1L));

        verify(usuarioRepositoryPort, never()).salvar(any());
    }

    @Test
    void naoCadastraEmEmpresaInativa() {
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantInativo()));

        assertThrows(RegraNegocioException.class, () -> service.cadastrar(dto("ana@teste.com"), 1L));

        verify(usuarioRepositoryPort, never()).salvar(any());
    }

    @Test
    void naoCadastraEmEmpresaNaoEncontrada() {
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.empty());

        assertThrows(RegraNegocioException.class, () -> service.cadastrar(dto("ana@teste.com"), 1L));

        verify(usuarioRepositoryPort, never()).salvar(any());
    }

    @Test
    void listaOsUsuariosDaEmpresaSemASenha() {
        Usuario ana = new Usuario(15L, "Ana", "ana@teste.com", "hash-da-senha", Perfil.OPERADOR, 1L);
        when(usuarioRepositoryPort.listar(1L, 0, 10)).thenReturn(new Pagina<>(List.of(ana), 0, 10, 1L));

        Pagina<UsuarioDTO> resultado = service.listar(1L, 0, 10);

        assertEquals("Ana", resultado.itens().get(0).getNome());
        assertEquals("ana@teste.com", resultado.itens().get(0).getEmail());
        assertNull(resultado.itens().get(0).getSenha());
        assertEquals(0, resultado.pagina());
        assertEquals(10, resultado.tamanho());
        assertEquals(1L, resultado.total());
    }

    // ---------- helpers ----------

    private Tenant tenantAtivo() {
        return new Tenant(1L, "Empresa Teste", "11222333000181", true);
    }

    private Tenant tenantInativo() {
        return new Tenant(1L, "Empresa Teste", "11222333000181", false);
    }

    private UsuarioDTO dto(String email) {
        UsuarioDTO d = new UsuarioDTO();
        d.setNome("Ana");
        d.setEmail(email);
        d.setSenha("Senha@123");
        d.setPerfil(Perfil.OPERADOR);
        return d;
    }

}
