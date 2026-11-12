package br.com.autodoc.api.adapters.in.controller;

import br.com.autodoc.api.adapters.in.service.TenantService;
import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TenantController.class)
@AutoConfigureMockMvc(addFilters = false)   // desliga o Spring Security neste teste
class TenantControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    TenantService tenantService;

    @Test
    void cadastroValidoDevolve201() throws Exception {
        when(tenantService.cadastrar(any(TenantDTO.class))).thenReturn(tenantDTO(3L));

        mockMvc.perform(post("/tenants")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                { "nomeFantasia": "Empresa Teste", "cnpj": "11222333000181", "ativo": true }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nomeFantasia").value("Empresa Teste"));
    }

    @Test
    void cnpjInvalidoDevolve400() throws Exception {
        mockMvc.perform(post("/tenants")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                { "nomeFantasia": "Empresa Teste", "cnpj": "11111111111111", "ativo": true }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(tenantService);
    }

    @Test
    void semNomeFantasiaDevolve400() throws Exception {
        mockMvc.perform(post("/tenants")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                { "cnpj": "11222333000181", "ativo": true }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(tenantService);
    }

    // ---------- helper ----------

    private TenantDTO tenantDTO(Long id) {
        TenantDTO dto = new TenantDTO();
        dto.setId(id);
        dto.setNomeFantasia("Empresa Teste");
        dto.setCnpj("11222333000181");
        dto.setAtivo(true);
        return dto;
    }
}
