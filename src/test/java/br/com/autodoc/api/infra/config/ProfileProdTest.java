package br.com.autodoc.api.infra.config;

import br.com.autodoc.api.TesteIntegracaoBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * A API sobe com o profile de produção, sem o Swagger e sem o SQL no log.
 */
@AutoConfigureMockMvc
@ActiveProfiles("prod")
class ProfileProdTest extends TesteIntegracaoBase {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    Environment environment;

    @Test
    void emProducaoOSwaggerEOSqlNoLogFicamDesligados() throws Exception {
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isNotFound());
        assertEquals("false", environment.getProperty("spring.jpa.show-sql"));
    }

    @Test
    void emProducaoASaudeResponde() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }
}
