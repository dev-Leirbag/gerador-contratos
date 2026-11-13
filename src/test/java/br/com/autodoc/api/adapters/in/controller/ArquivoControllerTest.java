package br.com.autodoc.api.adapters.in.controller;

import br.com.autodoc.api.adapters.in.service.ArquivoService;
import br.com.autodoc.api.application.domain.exceptions.RecursoNaoEncontradoException;
import br.com.autodoc.api.application.ports.out.TenantAtualPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_PDF;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ArquivoController.class)
@AutoConfigureMockMvc(addFilters = false)   // desliga o Spring Security neste teste
class ArquivoControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    ArquivoService arquivoService;

    @MockitoBean
    TenantAtualPort tenantAtualPort;

    @BeforeEach
    void setUp() {
        when(tenantAtualPort.tenantId()).thenReturn(1L);
    }

    @Test
    void devolveOPdf() throws Exception {
        when(arquivoService.baixar("tenants/1/contratos/9.pdf", 1L)).thenReturn(new byte[]{'%', 'P', 'D', 'F'});

        mockMvc.perform(get("/arquivos").param("chave", "tenants/1/contratos/9.pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(APPLICATION_PDF))
                .andExpect(content().bytes(new byte[]{'%', 'P', 'D', 'F'}));
    }

    @Test
    void arquivoDeOutraEmpresaDevolve404() throws Exception {
        when(arquivoService.baixar("tenants/2/contratos/9.pdf", 1L))
                .thenThrow(new RecursoNaoEncontradoException("Arquivo não encontrado"));

        mockMvc.perform(get("/arquivos").param("chave", "tenants/2/contratos/9.pdf"))
                .andExpect(status().isNotFound());
    }

    @Test
    void semAChaveDevolve400() throws Exception {
        mockMvc.perform(get("/arquivos"))
                .andExpect(status().isBadRequest());
    }
}
