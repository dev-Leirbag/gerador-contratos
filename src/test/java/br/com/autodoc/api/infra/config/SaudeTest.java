package br.com.autodoc.api.infra.config;

import br.com.autodoc.api.TesteIntegracaoBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * O servidor (Docker, balanceador) pergunta se a API está no ar, sem token. O resto do Actuator não existe.
 */
@AutoConfigureMockMvc
class SaudeTest extends TesteIntegracaoBase {

    @Autowired
    MockMvc mockMvc;

    @Test
    void aSaudeRespondeUpSemTokenESemDetalhes() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());   // não conta qual banco nem quanto disco
    }

    @Test
    void osOutrosEndpointsDoActuatorNaoAparecem() throws Exception {
        mockMvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/actuator/env").with(jwt())).andExpect(status().isNotFound());
        mockMvc.perform(get("/actuator/beans").with(jwt())).andExpect(status().isNotFound());
    }
}
