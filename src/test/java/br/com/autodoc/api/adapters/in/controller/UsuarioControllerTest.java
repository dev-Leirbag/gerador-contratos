package br.com.autodoc.api.adapters.in.controller;

import br.com.autodoc.api.adapters.in.service.UsuarioService;
import br.com.autodoc.api.adapters.in.web.dto.UsuarioDTO;
import br.com.autodoc.api.application.domain.Perfil;
import br.com.autodoc.api.application.ports.out.TenantAtualPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UsuarioController.class)
@AutoConfigureMockMvc(addFilters = false)   // desliga o Spring Security neste teste
class UsuarioControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    UsuarioService usuarioService;

    @MockitoBean
    TenantAtualPort tenantAtualPort;

    @BeforeEach
    void setUp() {
        when(tenantAtualPort.tenantId()).thenReturn(1L);
    }

    @Test
    void cadastroValidoDevolve201ESemASenha() throws Exception {
        UsuarioDTO criado = usuarioDTO(4L);
        criado.setSenha("hash-da-senha");   // mesmo que o service devolva a senha, a resposta não pode mostrá-la
        when(usuarioService.cadastrar(any(UsuarioDTO.class), eq(1L))).thenReturn(criado);

        mockMvc.perform(post("/usuarios")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                { "nome": "Ana", "email": "ana@teste.com", "senha": "Senha@123", "perfil": "OPERADOR" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("ana@teste.com"))
                .andExpect(jsonPath("$.senha").doesNotExist());
    }

    @Test
    void emailInvalidoDevolve400() throws Exception {
        mockMvc.perform(post("/usuarios")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                { "nome": "Ana", "email": "isto-nao-e-email", "senha": "Senha@123", "perfil": "OPERADOR" }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(usuarioService);
    }

    @Test
    void semPerfilDevolve400() throws Exception {
        mockMvc.perform(post("/usuarios")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                { "nome": "Ana", "email": "ana@teste.com", "senha": "Senha@123" }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(usuarioService);
    }

    // ---------- helper ----------

    private UsuarioDTO usuarioDTO(Long id) {
        UsuarioDTO dto = new UsuarioDTO();
        dto.setId(id);
        dto.setNome("Ana");
        dto.setEmail("ana@teste.com");
        dto.setPerfil(Perfil.OPERADOR);
        return dto;
    }
}
