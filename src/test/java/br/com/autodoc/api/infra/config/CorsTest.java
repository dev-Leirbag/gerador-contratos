package br.com.autodoc.api.infra.config;

import br.com.autodoc.api.TesteIntegracaoBase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.http.HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS;
import static org.springframework.http.HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS;
import static org.springframework.http.HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN;
import static org.springframework.http.HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS;
import static org.springframework.http.HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD;
import static org.springframework.http.HttpHeaders.ORIGIN;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Com duas origens configuradas. Antes de uma chamada com token, o navegador manda um OPTIONS (o "preflight")
 * perguntando se pode. O OPTIONS não leva o token, então a API tem que responder sem exigir login.
 */
@AutoConfigureMockMvc
@TestPropertySource(properties = "app.cors.origens=https://app.teste.com, https://www.teste.com")
class CorsTest extends TesteIntegracaoBase {

    @Autowired
    MockMvc mockMvc;

    @ParameterizedTest
    @ValueSource(strings = {"GET", "POST", "PUT", "PATCH"})
    void aOrigemConfiguradaPodeUsarTodosOsMetodosDaApi(String metodo) throws Exception {
        mockMvc.perform(options("/clientes")
                        .header(ORIGIN, "https://app.teste.com")
                        .header(ACCESS_CONTROL_REQUEST_METHOD, metodo)
                        .header(ACCESS_CONTROL_REQUEST_HEADERS, "authorization, content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string(ACCESS_CONTROL_ALLOW_ORIGIN, "https://app.teste.com"))
                .andExpect(header().string(ACCESS_CONTROL_ALLOW_METHODS, containsString(metodo)))
                .andExpect(header().string(ACCESS_CONTROL_ALLOW_HEADERS, containsString("authorization")));
    }

    @Test
    void aSegundaOrigemDaListaTambemPode() throws Exception {
        mockMvc.perform(options("/clientes")
                        .header(ORIGIN, "https://www.teste.com")
                        .header(ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(header().string(ACCESS_CONTROL_ALLOW_ORIGIN, "https://www.teste.com"));
    }

    @Test
    void outraOrigemEBloqueada() throws Exception {
        mockMvc.perform(options("/clientes")
                        .header(ORIGIN, "https://outro.com")
                        .header(ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    // Sem o header no 401, o front não conseguiria ler o erro nem saber que o token venceu
    @Test
    void oErroDeLoginTambemChegaAoFront() throws Exception {
        mockMvc.perform(get("/clientes").header(ORIGIN, "https://app.teste.com"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(ACCESS_CONTROL_ALLOW_ORIGIN, "https://app.teste.com"));
    }
}
