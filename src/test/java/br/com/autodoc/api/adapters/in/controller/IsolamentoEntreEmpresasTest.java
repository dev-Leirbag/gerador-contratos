package br.com.autodoc.api.adapters.in.controller;

import br.com.autodoc.api.TesteIntegracaoBase;
import br.com.autodoc.api.adapters.in.service.AutenticacaoService;
import br.com.autodoc.api.adapters.in.service.ClienteService;
import br.com.autodoc.api.adapters.in.service.TenantService;
import br.com.autodoc.api.adapters.in.service.UsuarioService;
import br.com.autodoc.api.adapters.in.web.dto.ClienteDTO;
import br.com.autodoc.api.adapters.in.web.dto.LoginDTO;
import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;
import br.com.autodoc.api.adapters.in.web.dto.UsuarioDTO;
import br.com.autodoc.api.application.domain.Perfil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prova que cada empresa só enxerga os próprios dados, com o tenant vindo do token (e não de um header).
 */
@AutoConfigureMockMvc
@Transactional      // desfaz os dados no fim de cada teste (o CNPJ da empresa é UNIQUE)
class IsolamentoEntreEmpresasTest extends TesteIntegracaoBase {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    TenantService tenantService;

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    ClienteService clienteService;

    @Autowired
    AutenticacaoService autenticacaoService;

    @Test
    void usuarioDaEmpresaANaoVeClienteDaEmpresaB() throws Exception {
        // dado: duas empresas, um usuário na A e um cliente na B
        TenantDTO empresaA = tenantService.cadastrar(novoTenant("Empresa A", "11222333000181"));
        TenantDTO empresaB = tenantService.cadastrar(novoTenant("Empresa B", "11444777000161"));
        usuarioService.cadastrar(novoUsuario("a@empresa-a.com", "Senha@123"), empresaA.getId());
        ClienteDTO clienteB = clienteService.cadastrar(novoCliente("52998224725"), empresaB.getId());

        // quando: o usuário da A (com o token da A) pede o cliente da B
        String tokenA = tokenDe("a@empresa-a.com", "Senha@123");

        // então: 404 (e não 403, para não revelar que o cliente existe)
        mockMvc.perform(get("/clientes/" + clienteB.getId())
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNotFound());
    }

    @Test
    void headerXTenantIdEhIgnorado() throws Exception {
        TenantDTO empresaA = tenantService.cadastrar(novoTenant("Empresa A", "11222333000181"));
        TenantDTO empresaB = tenantService.cadastrar(novoTenant("Empresa B", "11444777000161"));
        usuarioService.cadastrar(novoUsuario("a@empresa-a.com", "Senha@123"), empresaA.getId());
        ClienteDTO clienteB = clienteService.cadastrar(novoCliente("52998224725"), empresaB.getId());
        String tokenA = tokenDe("a@empresa-a.com", "Senha@123");

        // o usuário da A tenta "enganar" mandando o header da empresa B: não pode mudar nada
        mockMvc.perform(get("/clientes/" + clienteB.getId())
                        .header("Authorization", "Bearer " + tokenA)
                        .header("X-Tenant-Id", empresaB.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void oQueOUsuarioCadastraVaiParaAEmpresaDoTokenDele() throws Exception {
        TenantDTO empresaA = tenantService.cadastrar(novoTenant("Empresa A", "11222333000181"));
        TenantDTO empresaB = tenantService.cadastrar(novoTenant("Empresa B", "11444777000161"));
        usuarioService.cadastrar(novoUsuario("a@empresa-a.com", "Senha@123"), empresaA.getId());
        usuarioService.cadastrar(novoUsuario("b@empresa-b.com", "Senha@123"), empresaB.getId());

        // o usuário da A cadastra um cliente (mandando o header da B, que deve ser ignorado)
        mockMvc.perform(post("/clientes")
                        .header("Authorization", "Bearer " + tokenDe("a@empresa-a.com", "Senha@123"))
                        .header("X-Tenant-Id", empresaB.getId())
                        .contentType(APPLICATION_JSON)
                        .content(jsonDoCliente("529.982.247-25")))
                .andExpect(status().isCreated());

        // a A vê o cliente; a B não vê nada
        mockMvc.perform(get("/clientes").header("Authorization", "Bearer " + tokenDe("a@empresa-a.com", "Senha@123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1));
        mockMvc.perform(get("/clientes").header("Authorization", "Bearer " + tokenDe("b@empresa-b.com", "Senha@123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void adminSoListaOsUsuariosDaEmpresaDeleEmOrdemDeNomeESemASenha() throws Exception {
        TenantDTO empresaA = tenantService.cadastrar(novoTenant("Empresa A", "11222333000181"));
        TenantDTO empresaB = tenantService.cadastrar(novoTenant("Empresa B", "11444777000161"));
        usuarioService.cadastrar(novoUsuario("Zeca", "zeca@empresa-a.com", Perfil.ADMIN), empresaA.getId());
        usuarioService.cadastrar(novoUsuario("Ana", "ana@empresa-a.com", Perfil.OPERADOR), empresaA.getId());
        usuarioService.cadastrar(novoUsuario("Bruno", "bruno@empresa-b.com", Perfil.OPERADOR), empresaB.getId());

        mockMvc.perform(get("/usuarios").header("Authorization", "Bearer " + tokenDe("zeca@empresa-a.com", "Senha@123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))                    // o Bruno, da empresa B, não aparece
                .andExpect(jsonPath("$.itens[0].nome").value("Ana"))
                .andExpect(jsonPath("$.itens[1].nome").value("Zeca"))
                .andExpect(jsonPath("$.itens[0].perfil").value("OPERADOR"))
                .andExpect(jsonPath("$.itens[0].senha").doesNotExist());
    }

    @Test
    void aListaDeUsuariosRespeitaAPagina() throws Exception {
        TenantDTO empresaA = tenantService.cadastrar(novoTenant("Empresa A", "11222333000181"));
        usuarioService.cadastrar(novoUsuario("Zeca", "zeca@empresa-a.com", Perfil.ADMIN), empresaA.getId());
        usuarioService.cadastrar(novoUsuario("Ana", "ana@empresa-a.com", Perfil.OPERADOR), empresaA.getId());

        // páginas de 1 em 1: a segunda página traz só o segundo da ordem
        mockMvc.perform(get("/usuarios").param("pagina", "1").param("tamanho", "1")
                        .header("Authorization", "Bearer " + tokenDe("zeca@empresa-a.com", "Senha@123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens.length()").value(1))
                .andExpect(jsonPath("$.itens[0].nome").value("Zeca"))
                .andExpect(jsonPath("$.total").value(2));
    }

    @Test
    void operadorNaoListaOsUsuarios() throws Exception {
        TenantDTO empresaA = tenantService.cadastrar(novoTenant("Empresa A", "11222333000181"));
        usuarioService.cadastrar(novoUsuario("Ana", "ana@empresa-a.com", Perfil.OPERADOR), empresaA.getId());

        mockMvc.perform(get("/usuarios").header("Authorization", "Bearer " + tokenDe("ana@empresa-a.com", "Senha@123")))
                .andExpect(status().isForbidden());
    }

    // ---------- helpers ----------

    private String tokenDe(String email, String senha) {
        return autenticacaoService.autenticar(new LoginDTO(email, senha)).token();
    }

    private TenantDTO novoTenant(String nomeFantasia, String cnpj) {
        TenantDTO t = new TenantDTO();
        t.setNomeFantasia(nomeFantasia);
        t.setCnpj(cnpj);
        t.setAtivo(true);
        return t;
    }

    private UsuarioDTO novoUsuario(String email, String senha) {
        UsuarioDTO u = new UsuarioDTO();
        u.setNome("Usuário de teste");
        u.setEmail(email);
        u.setSenha(senha);
        u.setPerfil(Perfil.OPERADOR);
        return u;
    }

    private UsuarioDTO novoUsuario(String nome, String email, Perfil perfil) {
        UsuarioDTO u = novoUsuario(email, "Senha@123");
        u.setNome(nome);
        u.setPerfil(perfil);
        return u;
    }

    // Os mesmos campos obrigatórios do helper da task de Persistência (colunas NOT NULL da V3)
    private ClienteDTO novoCliente(String cpf) {
        ClienteDTO c = new ClienteDTO();
        c.setNomeCompleto("Maria da Silva");
        c.setCpf(cpf);
        c.setRg("1234567");
        c.setOrgaoEmissor("SSP");
        c.setDataNascimento(LocalDate.of(1990, 1, 1));
        c.setDataEmissao(LocalDate.of(2020, 1, 1));
        c.setDataValidade(LocalDate.of(2099, 1, 1));
        c.setNomeMae("Ana da Silva");
        c.setNaturalidade("São Paulo");
        return c;
    }

    private String jsonDoCliente(String cpf) {
        return """
                { "nomeCompleto": "Maria da Silva", "cpf": "%s", "rg": "1234567", "orgaoEmissor": "SSP",
                  "dataEmissao": "2020-01-01", "dataValidade": "2099-01-01", "dataNascimento": "1990-05-21",
                  "nomeMae": "Ana da Silva", "naturalidade": "São Paulo" }
                """.formatted(cpf);
    }
}
