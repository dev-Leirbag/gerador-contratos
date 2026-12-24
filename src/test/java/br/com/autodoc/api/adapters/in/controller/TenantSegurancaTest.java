package br.com.autodoc.api.adapters.in.controller;

import br.com.autodoc.api.TesteIntegracaoBase;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Com o Spring Security ligado: só o SUPER_ADMIN cria empresas, e a empresa nova já funciona com o admin dela.
 */
@AutoConfigureMockMvc
@Transactional      // desfaz os dados no fim de cada teste (o CNPJ e o e-mail são UNIQUE)
class TenantSegurancaTest extends TesteIntegracaoBase {

    @Autowired
    MockMvc mockMvc;

    @Test
    void operadorNaoCriaEmpresa() throws Exception {
        mockMvc.perform(post("/tenants").with(comPerfil("OPERADOR")).contentType(APPLICATION_JSON).content(novaEmpresa()))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminDeUmaEmpresaNaoCriaOutraEmpresa() throws Exception {
        mockMvc.perform(post("/tenants").with(comPerfil("ADMIN")).contentType(APPLICATION_JSON).content(novaEmpresa()))
                .andExpect(status().isForbidden());
    }

    @Test
    void superAdminCriaAEmpresaEOAdminDelaEntraETrabalha() throws Exception {
        // 1. o SUPER_ADMIN cria a empresa com o primeiro administrador
        String resposta = mockMvc.perform(post("/tenants").with(comPerfil("SUPER_ADMIN"))
                        .contentType(APPLICATION_JSON).content(novaEmpresa()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.administrador.email").value("fulano@nova.com"))
                .andExpect(jsonPath("$.administrador.senha").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        Number empresaId = JsonPath.read(resposta, "$.empresa.id");

        // 2. o admin novo faz login de verdade, e o token vem com a empresa nova
        String login = mockMvc.perform(post("/auth/login").contentType(APPLICATION_JSON)
                        .content("{ \"email\": \"fulano@nova.com\", \"senha\": \"Senha@123\" }"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(login, "$.token");

        // 3. e ele trabalha na empresa nova: cadastra um usuário dela (só ADMIN pode) e lista os clientes
        mockMvc.perform(post("/usuarios").header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                { "nome": "Operador", "email": "operador@nova.com", "senha": "Senha@123", "perfil": "OPERADOR" }
                                """))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/clientes").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));   // empresa nova: nenhum cliente das outras

        org.junit.jupiter.api.Assertions.assertNotNull(empresaId);
    }

    @Test
    void superAdminTambemValeComoAdmin() throws Exception {
        // a hierarquia de perfis: o SUPER_ADMIN passa no hasRole('ADMIN') do cadastro de usuários
        String resposta = mockMvc.perform(post("/tenants").with(comPerfil("SUPER_ADMIN"))
                        .contentType(APPLICATION_JSON).content(novaEmpresa()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number empresaId = JsonPath.read(resposta, "$.empresa.id");

        mockMvc.perform(post("/usuarios").with(comPerfil("SUPER_ADMIN", empresaId.longValue()))
                        .contentType(APPLICATION_JSON)
                        .content("""
                                { "nome": "Outro", "email": "outro@nova.com", "senha": "Senha@123", "perfil": "OPERADOR" }
                                """))
                .andExpect(status().isCreated());
    }

    @Test
    void cnpjRepetidoComPontuacaoDevolve422() throws Exception {
        mockMvc.perform(post("/tenants").with(comPerfil("SUPER_ADMIN")).contentType(APPLICATION_JSON).content(novaEmpresa()))
                .andExpect(status().isCreated());

        // o mesmo CNPJ, agora com pontuação, e outro e-mail
        mockMvc.perform(post("/tenants").with(comPerfil("SUPER_ADMIN"))
                        .contentType(APPLICATION_JSON)
                        .content("""
                                { "empresa": { "nomeFantasia": "Repetida", "cnpj": "12.345.678/0001-95", "ativo": true },
                                  "administrador": { "nome": "Outro", "email": "outro@nova.com", "senha": "Senha@123" } }
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Já existe um CNPJ cadastrado"));
    }

    @Test
    void superAdminListaTodasAsEmpresasEmOrdemDeNome() throws Exception {
        criarEmpresa("Zebra", "12345678000195", "zebra@nova.com");
        criarEmpresa("Abelha", "11444777000161", "abelha@nova.com");

        String resposta = mockMvc.perform(get("/tenants").param("tamanho", "100").with(comPerfil("SUPER_ADMIN")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // o banco dos testes pode ter outras empresas: confere só a ordem das duas criadas aqui
        List<String> nomes = JsonPath.read(resposta, "$.itens[*].nomeFantasia");
        assertTrue(nomes.contains("Abelha") && nomes.contains("Zebra"), "vieram: " + nomes);
        assertTrue(nomes.indexOf("Abelha") < nomes.indexOf("Zebra"), "fora de ordem: " + nomes);
    }

    // Sem esta regra, o administrador de uma empresa viraria quem opera a plataforma e veria todas as outras
    @Test
    void ninguemCriaUmSuperAdminPeloCadastroDeUsuarios() throws Exception {
        String resposta = mockMvc.perform(post("/tenants").with(comPerfil("SUPER_ADMIN"))
                        .contentType(APPLICATION_JSON).content(novaEmpresa()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number empresaId = JsonPath.read(resposta, "$.empresa.id");

        for (String perfilDeQuemPede : new String[]{"ADMIN", "SUPER_ADMIN"}) {
            mockMvc.perform(post("/usuarios").with(comPerfil(perfilDeQuemPede, empresaId.longValue()))
                            .contentType(APPLICATION_JSON)
                            .content("""
                                    { "nome": "Intruso", "email": "intruso@nova.com", "senha": "Senha@123", "perfil": "SUPER_ADMIN" }
                                    """))
                    .andExpect(status().isUnprocessableEntity());
        }

        // e nada foi salvo: a empresa continua só com o administrador dela
        mockMvc.perform(get("/usuarios").with(comPerfil("ADMIN", empresaId.longValue())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void aListaDeEmpresasRespeitaAPagina() throws Exception {
        criarEmpresa("Zebra", "12345678000195", "zebra@nova.com");
        criarEmpresa("Abelha", "11444777000161", "abelha@nova.com");

        mockMvc.perform(get("/tenants").param("tamanho", "1").with(comPerfil("SUPER_ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens.length()").value(1))
                .andExpect(jsonPath("$.total").value(greaterThanOrEqualTo(2)));
    }

    @Test
    void adminEOperadorNaoListamAsEmpresas() throws Exception {
        mockMvc.perform(get("/tenants").with(comPerfil("ADMIN"))).andExpect(status().isForbidden());
        mockMvc.perform(get("/tenants").with(comPerfil("OPERADOR"))).andExpect(status().isForbidden());
    }

    // ---------- helpers ----------

    private void criarEmpresa(String nomeFantasia, String cnpj, String emailDoAdmin) throws Exception {
        mockMvc.perform(post("/tenants").with(comPerfil("SUPER_ADMIN")).contentType(APPLICATION_JSON)
                        .content("""
                                { "empresa": { "nomeFantasia": "%s", "cnpj": "%s", "ativo": true },
                                  "administrador": { "nome": "Fulano", "email": "%s", "senha": "Senha@123" } }
                                """.formatted(nomeFantasia, cnpj, emailDoAdmin)))
                .andExpect(status().isCreated());
    }

    private RequestPostProcessor comPerfil(String perfil) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + perfil));
    }

    private RequestPostProcessor comPerfil(String perfil, Long empresaId) {
        return jwt().jwt(token -> token.claim("tenantId", empresaId))
                .authorities(new SimpleGrantedAuthority("ROLE_" + perfil));
    }

    private String novaEmpresa() {
        return """
                { "empresa": { "nomeFantasia": "Nova Empresa", "cnpj": "12345678000195", "ativo": true },
                  "administrador": { "nome": "Fulano", "email": "fulano@nova.com", "senha": "Senha@123" } }
                """;
    }
}
