package br.com.autodoc.api.infra.config;

import br.com.autodoc.api.TesteIntegracaoBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Fora do profile dev, o Swagger fica desligado: a documentação não existe.
 */
@AutoConfigureMockMvc
class OpenApiDesligadoTest extends TesteIntegracaoBase {

    @Autowired
    MockMvc mockMvc;

    @Test
    void semOProfileDevADocumentacaoDevolve404() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isNotFound());
    }
}
