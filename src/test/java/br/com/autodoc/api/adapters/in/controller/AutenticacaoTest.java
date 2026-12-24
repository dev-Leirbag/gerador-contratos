package br.com.autodoc.api.adapters.in.controller;

import br.com.autodoc.api.TesteIntegracaoBase;
import br.com.autodoc.api.adapters.in.service.TenantService;
import br.com.autodoc.api.adapters.in.service.UsuarioService;
import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;
import br.com.autodoc.api.adapters.in.web.dto.UsuarioDTO;
import br.com.autodoc.api.application.domain.Perfil;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * O login de verdade: gera o token pelo endpoint e usa esse token nas chamadas seguintes.
 */
@AutoConfigureMockMvc
@Transactional      // desfaz os dados no fim de cada teste (o CNPJ da empresa é UNIQUE)
class AutenticacaoTest extends TesteIntegracaoBase {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    TenantService tenantService;

    @Autowired
    UsuarioService usuarioService;

    @Test
    void semTokenDevolve401() throws Exception {
        mockMvc.perform(get("/clientes"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenInvalidoDevolve401() throws Exception {
        mockMvc.perform(get("/clientes").header("Authorization", "Bearer isto-nao-e-um-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginComSenhaCertaDevolveOToken() throws Exception {
        criarUsuario("ana@teste.com", "Senha@123", Perfil.OPERADOR);

        mockMvc.perform(post("/auth/login").contentType(APPLICATION_JSON)
                        .content("{ \"email\": \"ana@teste.com\", \"senha\": \"Senha@123\" }"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void senhaErradaDevolve401ComAMensagemPadrao() throws Exception {
        criarUsuario("ana@teste.com", "Senha@123", Perfil.OPERADOR);

        mockMvc.perform(post("/auth/login").contentType(APPLICATION_JSON)
                        .content("{ \"email\": \"ana@teste.com\", \"senha\": \"errada\" }"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("E-mail ou senha inválidos"));
    }

    @Test
    void emailInexistenteDevolveAMesmaMensagem() throws Exception {
        mockMvc.perform(post("/auth/login").contentType(APPLICATION_JSON)
                        .content("{ \"email\": \"ninguem@teste.com\", \"senha\": \"Senha@123\" }"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("E-mail ou senha inválidos"));
    }

    @Test
    void comOTokenDoLoginAcessaAApi() throws Exception {
        criarUsuario("ana@teste.com", "Senha@123", Perfil.OPERADOR);
        String token = login("ana@teste.com", "Senha@123");

        mockMvc.perform(get("/clientes")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void operadorNaoPodeCadastrarUsuario() throws Exception {
        criarUsuario("ana@teste.com", "Senha@123", Perfil.OPERADOR);
        String token = login("ana@teste.com", "Senha@123");

        mockMvc.perform(post("/usuarios")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content(jsonDeUsuario("novo@teste.com")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Acesso negado"));
    }

    @Test
    void adminPodeCadastrarUsuario() throws Exception {
        criarUsuario("admin@empresa.com", "Senha@123", Perfil.ADMIN);
        String token = login("admin@empresa.com", "Senha@123");

        mockMvc.perform(post("/usuarios")
                        .header("Authorization", "Bearer " + token)
                        .contentType(APPLICATION_JSON)
                        .content(jsonDeUsuario("novo@teste.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("novo@teste.com"));
    }

    @Test
    void meDevolveOUsuarioDoTokenEAEmpresaSemASenha() throws Exception {
        Long empresaId = criarUsuario("ana@teste.com", "Senha@123", Perfil.ADMIN);
        String token = login("ana@teste.com", "Senha@123");

        mockMvc.perform(get("/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Usuário de teste"))
                .andExpect(jsonPath("$.email").value("ana@teste.com"))
                .andExpect(jsonPath("$.perfil").value("ADMIN"))
                .andExpect(jsonPath("$.empresa.id").value(empresaId))
                .andExpect(jsonPath("$.empresa.nomeFantasia").value("Empresa Teste"))
                .andExpect(jsonPath("$.senha").doesNotExist());
    }

    @Test
    void meSemTokenDevolve401() throws Exception {
        mockMvc.perform(get("/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- helpers ----------

    // Cria uma empresa e um usuário nela. Devolve o id da empresa.
    private Long criarUsuario(String email, String senha, Perfil perfil) {
        TenantDTO novaEmpresa = new TenantDTO();
        novaEmpresa.setNomeFantasia("Empresa Teste");
        novaEmpresa.setCnpj("11222333000181");
        novaEmpresa.setAtivo(true);
        TenantDTO empresa = tenantService.cadastrar(novaEmpresa);

        UsuarioDTO usuario = new UsuarioDTO();
        usuario.setNome("Usuário de teste");
        usuario.setEmail(email);
        usuario.setSenha(senha);
        usuario.setPerfil(perfil);
        usuarioService.cadastrar(usuario, empresa.getId());
        return empresa.getId();
    }

    // Faz o login pelo endpoint e devolve o token
    private String login(String email, String senha) throws Exception {
        String resposta = mockMvc.perform(post("/auth/login").contentType(APPLICATION_JSON)
                        .content("{ \"email\": \"" + email + "\", \"senha\": \"" + senha + "\" }"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(resposta, "$.token");
    }

    private String jsonDeUsuario(String email) {
        return "{ \"nome\": \"Novo\", \"email\": \"" + email + "\", \"senha\": \"Senha@123\", \"perfil\": \"OPERADOR\" }";
    }
}
