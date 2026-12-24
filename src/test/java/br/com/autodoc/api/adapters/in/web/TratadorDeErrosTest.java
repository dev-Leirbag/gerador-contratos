package br.com.autodoc.api.adapters.in.web;

import br.com.autodoc.api.adapters.in.controller.ClienteController;
import br.com.autodoc.api.adapters.in.service.ClienteService;
import br.com.autodoc.api.adapters.in.service.DocumentoService;
import br.com.autodoc.api.application.domain.exceptions.CredenciaisInvalidasException;
import br.com.autodoc.api.application.domain.exceptions.RecursoNaoEncontradoException;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.TenantAtualPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Usa o ClienteController com o service mockado: o mock lança a exceção,
 * e conferimos o que o TratadorDeErros devolve.
 */
@WebMvcTest(ClienteController.class)
@AutoConfigureMockMvc(addFilters = false)   // sem Spring Security neste teste
class TratadorDeErrosTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    ClienteService clienteService;

    @MockitoBean
    DocumentoService documentoService;

    @MockitoBean
    TenantAtualPort tenantAtualPort;

    @BeforeEach
    void setUp() {
        when(tenantAtualPort.tenantId()).thenReturn(1L);
    }

    @Test
    void dadosInvalidosDevolve400ComOsCampos() throws Exception {
        mockMvc.perform(post("/clientes")
                        .contentType(APPLICATION_JSON)
                        .content(jsonDoClienteSemNomeMae()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Dados inválidos"))
                .andExpect(jsonPath("$.detail").value("Um ou mais campos estão inválidos"))
                .andExpect(jsonPath("$.campos[0].campo").value("nomeMae"))
                .andExpect(jsonPath("$.campos[0].mensagem").value("O nome da mãe é obrigatório"));
    }

    @Test
    void cpfAusenteDevolveMensagemEmPortugues() throws Exception {
        mockMvc.perform(post("/clientes")
                        .contentType(APPLICATION_JSON)
                        .content(jsonDoClienteSemCpf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[0].campo").value("cpf"))
                .andExpect(jsonPath("$.campos[0].mensagem").value("O CPF é obrigatório"));
    }

    @Test
    void credenciaisInvalidasDevolve401() throws Exception {
        when(clienteService.buscarPorId(1L, 1L)).thenThrow(new CredenciaisInvalidasException());

        mockMvc.perform(get("/clientes/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Não autorizado"))
                .andExpect(jsonPath("$.detail").value("E-mail ou senha inválidos"));
    }

    @Test
    void acessoNegadoDevolve403EnaoCaiNoErroInesperado() throws Exception {
        when(clienteService.buscarPorId(1L, 1L)).thenThrow(new AccessDeniedException("negado"));

        mockMvc.perform(get("/clientes/1"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Acesso negado"));
    }

    @Test
    void recursoNaoEncontradoDevolve404() throws Exception {
        when(clienteService.buscarPorId(1L, 1L)).thenThrow(new RecursoNaoEncontradoException("Cliente não encontrado"));

        mockMvc.perform(get("/clientes/1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Não encontrado"))
                .andExpect(jsonPath("$.detail").value("Cliente não encontrado"));
    }

    @Test
    void duplicidadeNoBancoDevolve409() throws Exception {
        when(clienteService.buscarPorId(1L, 1L)).thenThrow(new DataIntegrityViolationException("duplicado"));

        mockMvc.perform(get("/clientes/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflito"))
                .andExpect(jsonPath("$.detail").value("Já existe um registro com esses dados"));
    }

    @Test
    void regraDeNegocioDevolve422() throws Exception {
        when(clienteService.buscarPorId(1L, 1L))
                .thenThrow(new RegraNegocioException("O cliente precisa ser maior de idade"));

        mockMvc.perform(get("/clientes/1"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.title").value("Regra de negócio"))
                .andExpect(jsonPath("$.detail").value("O cliente precisa ser maior de idade"));
    }

    @Test
    void erroInesperadoDevolve500SemVazarODetalhe() throws Exception {
        when(clienteService.buscarPorId(1L, 1L)).thenThrow(new RuntimeException("senha do banco: 123"));

        mockMvc.perform(get("/clientes/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.title").value("Erro inesperado"))
                .andExpect(jsonPath("$.detail").value("Ocorreu um erro. Tente novamente."))
                .andExpect(content().string(not(containsString("senha do banco"))))   // o detalhe NÃO pode vazar
                .andExpect(content().string(not(containsString("RuntimeException"))));  // nem o stack trace
    }

    @Test
    void jsonMalformadoContinuaDevolvendo400EnaoCaiNoErroInesperado() throws Exception {
        mockMvc.perform(post("/clientes")
                        .contentType(APPLICATION_JSON)
                        .content("{ isto não é JSON"))
                .andExpect(status().isBadRequest());
    }

    // ---------- helpers ----------

    private String jsonDoClienteSemNomeMae() {
        return """
                { "nomeCompleto": "Maria da Silva", "cpf": "529.982.247-25", "rg": "1234567", "orgaoEmissor": "SSP",
                  "dataEmissao": "2020-01-01", "dataValidade": "2030-01-01", "dataNascimento": "1990-05-21",
                  "naturalidade": "São Paulo" }
                """;
    }

    private String jsonDoClienteSemCpf() {
        return """
                { "nomeCompleto": "Maria da Silva", "rg": "1234567", "orgaoEmissor": "SSP",
                  "dataEmissao": "2020-01-01", "dataValidade": "2030-01-01", "dataNascimento": "1990-05-21",
                  "nomeMae": "Ana da Silva", "naturalidade": "São Paulo" }
                """;
    }
}
