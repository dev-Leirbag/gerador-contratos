package br.com.autodoc.api.adapters.in.controller;

import br.com.autodoc.api.adapters.in.service.TenantService;
import br.com.autodoc.api.adapters.in.web.dto.AdministradorDTO;
import br.com.autodoc.api.adapters.in.web.dto.CadastroEmpresaDTO;
import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItems;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Só o formato do pedido e da resposta. Quem pode cadastrar (SUPER_ADMIN) é testado no TenantSegurancaTest,
 * com o Spring Security ligado.
 */
@WebMvcTest(TenantController.class)
@AutoConfigureMockMvc(addFilters = false)   // desliga o Spring Security neste teste
class TenantControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    TenantService tenantService;

    @Test
    void cadastroValidoDevolve201ComAEmpresaEOAdministradorSemASenha() throws Exception {
        when(tenantService.cadastrarComAdministrador(any(CadastroEmpresaDTO.class))).thenReturn(criado());

        mockMvc.perform(post("/tenants")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                { "empresa": { "nomeFantasia": "Nova Empresa", "cnpj": "11222333000181", "ativo": true },
                                  "administrador": { "nome": "Fulano", "email": "fulano@nova.com", "senha": "Senha@123" } }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.empresa.id").value(3))
                .andExpect(jsonPath("$.administrador.id").value(30))
                .andExpect(jsonPath("$.administrador.senha").doesNotExist());
    }

    @Test
    void semOAdministradorDevolve400() throws Exception {
        mockMvc.perform(post("/tenants")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                { "empresa": { "nomeFantasia": "Nova Empresa", "cnpj": "11222333000181", "ativo": true } }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[*].campo").value(hasItems("administrador")));

        verifyNoInteractions(tenantService);
    }

    @Test
    void cnpjInvalidoEEmailInvalidoDevolvem400ApontandoOsCampos() throws Exception {
        mockMvc.perform(post("/tenants")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                { "empresa": { "nomeFantasia": "Nova Empresa", "cnpj": "11111111111111", "ativo": true },
                                  "administrador": { "nome": "Fulano", "email": "nao-e-email", "senha": "Senha@123" } }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[*].campo").value(hasItems("empresa.cnpj", "administrador.email")));

        verifyNoInteractions(tenantService);
    }

    // ---------- helper ----------

    private CadastroEmpresaDTO criado() {
        TenantDTO empresa = new TenantDTO();
        empresa.setId(3L);
        empresa.setNomeFantasia("Nova Empresa");
        empresa.setCnpj("11222333000181");
        empresa.setAtivo(true);
        AdministradorDTO admin = new AdministradorDTO();
        admin.setId(30L);
        admin.setNome("Fulano");
        admin.setEmail("fulano@nova.com");
        return new CadastroEmpresaDTO(empresa, admin);
    }
}
