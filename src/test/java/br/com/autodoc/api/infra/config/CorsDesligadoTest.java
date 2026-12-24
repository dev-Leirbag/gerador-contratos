package br.com.autodoc.api.infra.config;

import br.com.autodoc.api.TesteIntegracaoBase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.http.HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN;
import static org.springframework.http.HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD;
import static org.springframework.http.HttpHeaders.ORIGIN;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * O padrão (CORS_ORIGENS vazio): a API responde como se o CORS não existisse.
 */
@AutoConfigureMockMvc
class CorsDesligadoTest extends TesteIntegracaoBase {

    @Autowired
    MockMvc mockMvc;

    // Atrás de um proxy, o navegador manda o Origin até no mesmo endereço: ele não pode atrapalhar
    @Test
    void aOrigemEIgnorada() throws Exception {
        mockMvc.perform(get("/actuator/health").header(ORIGIN, "https://app.teste.com"))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist(ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    void oPreflightContinuaExigindoLogin() throws Exception {
        mockMvc.perform(options("/clientes")
                        .header(ORIGIN, "https://app.teste.com")
                        .header(ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist(ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @ParameterizedTest
    @ValueSource(strings = {"*", "https://*.teste.com", "app.teste.com", "https://app.teste.com/", "https://app.teste.com/login"})
    void umaOrigemInvalidaNaoDeixaAApiSubir(String origem) {
        assertThrows(IllegalArgumentException.class, () -> SegurancaConfig.corsPara(List.of(origem)));
    }
}
