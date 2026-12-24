package br.com.autodoc.api.infra.config;

import br.com.autodoc.api.TesteIntegracaoBase;
import br.com.autodoc.api.adapters.in.service.TenantService;
import br.com.autodoc.api.application.domain.Usuario;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;
import br.com.autodoc.api.application.ports.out.UsuarioRepositoryPort;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * A classe é montada aqui, com os beans de verdade, em vez de subir o Spring com o profile prod:
 * assim o teste escolhe as variáveis, e nada fica gravado no banco que os outros testes usam.
 */
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
@Transactional       // desfaz tudo no fim, inclusive a limpeza do banco
class PrimeiroAcessoProdTest extends TesteIntegracaoBase {

    static final String EMAIL = "dono@primeiroacesso.com";
    static final String SENHA = "SenhaDoPrimeiroAcesso1";
    static final String CNPJ = "11.444.777/0001-61";

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UsuarioRepositoryPort usuarioRepositoryPort;

    @Autowired
    TenantRepositoryPort tenantRepositoryPort;

    @Autowired
    TenantService tenantService;

    @Autowired
    Validator validator;

    @Autowired
    TransactionTemplate transactionTemplate;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    EntityManager entityManager;

    @BeforeEach
    void bancoVazio() {
        jdbcTemplate.update("DELETE FROM tb_contrato");
        jdbcTemplate.update("DELETE FROM tb_cliente");
        jdbcTemplate.update("DELETE FROM tb_usuario");
        jdbcTemplate.update("DELETE FROM tb_tenant");
    }

    @Test
    void comOBancoVazioCriaOAcessoEEleEntraComoSuperAdmin() throws Exception {
        primeiroAcesso(EMAIL, SENHA, "Minha Empresa", CNPJ).run();

        String resposta = mockMvc.perform(post("/auth/login").contentType(APPLICATION_JSON)
                        .content("{ \"email\": \"" + EMAIL + "\", \"senha\": \"" + SENHA + "\" }"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(resposta, "$.token");

        // listar todas as empresas é só do SUPER_ADMIN
        mockMvc.perform(get("/tenants").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
    }

    @Test
    void reiniciarNaoCriaOutroUsuarioNemMudaASenha() {
        primeiroAcesso(EMAIL, SENHA, "Minha Empresa", CNPJ).run();
        entityManager.flush();
        Usuario antes = usuarioRepositoryPort.buscarPorEmail(EMAIL).orElseThrow();

        primeiroAcesso(EMAIL, "OutraSenha1", "Minha Empresa", CNPJ).run();
        primeiroAcesso("outro@primeiroacesso.com", SENHA, "Minha Empresa", CNPJ).run();   // nem trocando o e-mail
        entityManager.flush();

        assertEquals(antes.getSenha(), usuarioRepositoryPort.buscarPorEmail(EMAIL).orElseThrow().getSenha());
        assertEquals(1, jdbcTemplate.queryForObject("SELECT count(*) FROM tb_usuario", Integer.class));
    }

    @Test
    void semAsVariaveisNaoCriaNadaEAvisaQuaisFaltam(CapturedOutput log) {
        assertDoesNotThrow(() -> primeiroAcesso("", SENHA, "Minha Empresa", "").run());

        assertEquals(0, tenantRepositoryPort.listar(0, 1).total());
        assertTrue(log.getAll().contains("preencha: [ADMIN_EMAIL, EMPRESA_CNPJ]"));
    }

    @Test
    void cnpjOuEmailErradoNaoCriaNadaEExplica() {
        IllegalStateException erro = assertThrows(IllegalStateException.class,
                () -> primeiroAcesso("sem-arroba", SENHA, "Minha Empresa", "11.111.111/1111-11").run());

        assertTrue(erro.getMessage().contains("O e-mail do administrador é inválido"), erro.getMessage());
        assertTrue(erro.getMessage().contains("CNPJ"), erro.getMessage());
        assertFalse(erro.getMessage().contains("sem-arroba"), "o valor não pode ir para o log");
        assertEquals(0, tenantRepositoryPort.listar(0, 1).total());
    }

    @Test
    void oEmailEASenhaNaoAparecemNoLog(CapturedOutput log) {
        primeiroAcesso(EMAIL, SENHA, "Minha Empresa", CNPJ).run();
        entityManager.flush();

        assertTrue(log.getAll().contains("Primeiro acesso criado"));
        assertFalse(log.getAll().contains(EMAIL));
        assertFalse(log.getAll().contains(SENHA));
    }

    private PrimeiroAcessoProd primeiroAcesso(String email, String senha, String nomeEmpresa, String cnpj) {
        return new PrimeiroAcessoProd(usuarioRepositoryPort, tenantRepositoryPort, tenantService, validator,
                transactionTemplate, email, senha, nomeEmpresa, cnpj);
    }
}
