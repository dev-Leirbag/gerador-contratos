package br.com.autodoc.api.adapters.in.controller;

import br.com.autodoc.api.adapters.in.service.ClienteService;
import br.com.autodoc.api.adapters.in.service.DocumentoService;
import br.com.autodoc.api.adapters.in.web.dto.ClienteDTO;
import br.com.autodoc.api.application.domain.Pagina;
import br.com.autodoc.api.application.ports.out.TenantAtualPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ClienteController.class)
@AutoConfigureMockMvc(addFilters = false)   // desliga o Spring Security neste teste
class ClienteControllerTest {

    @Autowired
    MockMvc mockMvc;

    // O service é um mock: aqui só testamos o controller (JSON, validação e status HTTP)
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
    void cadastroValidoDevolve201() throws Exception {
        when(clienteService.cadastrar(any(ClienteDTO.class), eq(1L))).thenReturn(clienteDTO(7L));

        mockMvc.perform(post("/clientes")
                        .contentType(APPLICATION_JSON)
                        .content(jsonDoCliente("529.982.247-25")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7));
    }

    @Test
    void cpfInvalidoDevolve400() throws Exception {
        mockMvc.perform(post("/clientes")
                        .contentType(APPLICATION_JSON)
                        .content(jsonDoCliente("111.111.111-11")))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(clienteService);   // nem chegou no service
    }

    @Test
    void buscaClientePorId() throws Exception {
        when(clienteService.buscarPorId(7L, 1L)).thenReturn(clienteDTO(7L));

        mockMvc.perform(get("/clientes/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.nomeCompleto").value("Maria da Silva"));
    }

    @Test
    void listaClientesPaginados() throws Exception {
        when(clienteService.listar(1L, 0, 20))
                .thenReturn(new Pagina<>(List.of(clienteDTO(7L)), 0, 20, 1L));

        mockMvc.perform(get("/clientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[0].id").value(7))
                .andExpect(jsonPath("$.pagina").value(0))
                .andExpect(jsonPath("$.tamanho").value(20))
                .andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void atualizaCliente() throws Exception {
        when(clienteService.atualizar(eq(7L), any(ClienteDTO.class), eq(1L))).thenReturn(clienteDTO(7L));

        mockMvc.perform(put("/clientes/7")
                        .contentType(APPLICATION_JSON)
                        .content(jsonDoCliente("529.982.247-25")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7));
    }

    @Test
    void atualizarComDadosInvalidosDevolve400() throws Exception {
        mockMvc.perform(put("/clientes/7")
                        .contentType(APPLICATION_JSON)
                        .content(jsonDoCliente("111.111.111-11")))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(clienteService);
    }

    // ---------- helpers ----------

    // O JSON precisa ter TODOS os campos obrigatórios (@NotBlank/@NotNull) do ClienteDTO
    private String jsonDoCliente(String cpf) {
        return """
                { "nomeCompleto": "Maria da Silva", "cpf": "%s", "rg": "1234567", "orgaoEmissor": "SSP",
                  "dataEmissao": "2020-01-01", "dataValidade": "2030-01-01", "dataNascimento": "1990-05-21",
                  "nomeMae": "Ana da Silva", "naturalidade": "São Paulo" }
                """.formatted(cpf);
    }

    private ClienteDTO clienteDTO(Long id) {
        ClienteDTO dto = new ClienteDTO();
        dto.setId(id);
        dto.setNomeCompleto("Maria da Silva");
        dto.setCpf("52998224725");
        dto.setRg("1234567");
        dto.setOrgaoEmissor("SSP");
        dto.setDataEmissao(LocalDate.of(2020, 1, 1));
        dto.setDataValidade(LocalDate.of(2030, 1, 1));
        dto.setDataNascimento(LocalDate.of(1990, 5, 21));
        dto.setNomeMae("Ana da Silva");
        dto.setNaturalidade("São Paulo");
        return dto;
    }
}
