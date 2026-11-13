package br.com.autodoc.api.infra.config;

import br.com.autodoc.api.TesteIntegracaoBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Com o Swagger ligado (como no profile dev): a documentação abre sem token e vem separada por abas.
 */
@AutoConfigureMockMvc
@TestPropertySource(properties = {"springdoc.api-docs.enabled=true", "springdoc.swagger-ui.enabled=true"})
class OpenApiTest extends TesteIntegracaoBase {

    @Autowired
    MockMvc mockMvc;

    @Test
    void aDocumentacaoVemSeparadaPorAbasNaOrdemCerta() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))   // sem token: a rota é pública
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags[*].name").value(contains("Login", "Empresa", "Usuário", "Cliente", "Contrato", "Documento", "Arquivo")))
                .andExpect(jsonPath("$.paths['/auth/login'].post.tags[0]").value("Login"))
                .andExpect(jsonPath("$.paths['/tenants'].post.tags[0]").value("Empresa"))
                .andExpect(jsonPath("$.paths['/usuarios'].post.tags[0]").value("Usuário"))
                .andExpect(jsonPath("$.paths['/clientes'].post.tags[0]").value("Cliente"))
                .andExpect(jsonPath("$.paths['/contratos'].post.tags[0]").value("Contrato"))
                .andExpect(jsonPath("$.paths['/documentos/extracao'].post.tags[0]").value("Documento"));
    }

    @Test
    void temOBotaoParaColarOToken() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.token.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes.token.bearerFormat").value("JWT"));
    }

    @Test
    void naoPedeMaisOCampoDoTenantPoisEleVemDoToken() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/clientes'].get.parameters[*].name").value(not(hasItem("X-Tenant-Id"))))
                .andExpect(jsonPath("$.paths['/contratos'].post.parameters").doesNotExist());
    }

    @Test
    void aPaginaDoSwaggerAbreSemToken() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    @Test
    void depoisDoLoginOTokenEAutorizadoSozinho() throws Exception {
        // a configuração da página do Swagger leva o interceptador que autoriza o token depois do login
        mockMvc.perform(get("/swagger-ui/swagger-initializer.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("responseInterceptor")))
                .andExpect(content().string(containsString("/auth/login")))
                .andExpect(content().string(containsString("window.ui.preauthorizeApiKey('token', resposta.body.token)")));
    }

    @Test
    void oLoginNaoListaOutrasAbas() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/auth/login'].post.tags").value(not(hasItem("Usuário"))));
    }
}
