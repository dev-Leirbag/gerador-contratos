package br.com.autodoc.api.adapters.in.controller;

import br.com.autodoc.api.adapters.in.service.ContratoService;
import br.com.autodoc.api.adapters.in.service.GeracaoContratoService;
import br.com.autodoc.api.adapters.in.web.dto.ContratoDTO;
import br.com.autodoc.api.adapters.in.web.dto.LinkDownloadDTO;
import br.com.autodoc.api.application.domain.Pagina;
import br.com.autodoc.api.application.domain.StatusContrato;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.TenantAtualPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ContratoController.class)
@AutoConfigureMockMvc(addFilters = false)   // desliga o Spring Security neste teste
class ContratoControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    ContratoService contratoService;

    @MockitoBean
    GeracaoContratoService geracaoContratoService;

    @MockitoBean
    TenantAtualPort tenantAtualPort;

    @BeforeEach
    void setUp() {
        when(tenantAtualPort.tenantId()).thenReturn(1L);
    }

    @Test
    void criacaoValidaDevolve201() throws Exception {
        when(contratoService.criar(any(ContratoDTO.class), eq(1L)))
                .thenReturn(contratoDTO(10L, StatusContrato.PENDENTE));

        mockMvc.perform(post("/contratos")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                { "tipoContrato": "PRESTACAO_SERVICO", "clienteId": 5 }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE"));
    }

    @Test
    void tipoDeContratoComCaracteresEstranhosDevolve400() throws Exception {
        // o tipo vira o nome do arquivo do modelo: "../" e minúsculas não passam
        mockMvc.perform(post("/contratos")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                { "tipoContrato": "../../outro", "clienteId": 5 }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[0].campo").value("tipoContrato"));

        verifyNoInteractions(contratoService);
    }

    @Test
    void criacaoSemClienteDevolve400() throws Exception {
        mockMvc.perform(post("/contratos")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                { "tipoContrato": "PRESTACAO_SERVICO" }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(contratoService);
    }

    @Test
    void buscaContratoPorId() throws Exception {
        when(contratoService.buscarPorId(10L, 1L)).thenReturn(contratoDTO(10L, StatusContrato.PENDENTE));

        mockMvc.perform(get("/contratos/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.tipoContrato").value("PRESTACAO_SERVICO"));
    }

    @Test
    void listaContratosFiltrandoPorStatus() throws Exception {
        when(contratoService.listar(1L, StatusContrato.GERADO, 0, 20))
                .thenReturn(new Pagina<>(List.of(contratoDTO(10L, StatusContrato.GERADO)), 0, 20, 1L));

        mockMvc.perform(get("/contratos").param("status", "GERADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[0].status").value("GERADO"))
                .andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void listarSemStatusNaoFiltra() throws Exception {
        when(contratoService.listar(1L, null, 0, 20)).thenReturn(new Pagina<>(List.of(), 0, 20, 0L));

        mockMvc.perform(get("/contratos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));

        verify(contratoService).listar(1L, null, 0, 20);   // o status opcional chega como null
    }

    @Test
    void statusInvalidoNaListagemDevolve400() throws Exception {
        mockMvc.perform(get("/contratos").param("status", "XPTO"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(contratoService);
    }

    @Test
    void listaOsTiposDeContratoDisponiveis() throws Exception {
        when(contratoService.tiposDisponiveis()).thenReturn(List.of("PRESTACAO_SERVICO"));

        mockMvc.perform(get("/contratos/tipos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("PRESTACAO_SERVICO"));

        verify(contratoService, never()).buscarPorId(any(), any());   // "tipos" não foi lido como um id
    }

    @Test
    void cancelaContrato() throws Exception {
        when(contratoService.cancelar(10L, 1L)).thenReturn(contratoDTO(10L, StatusContrato.CANCELADO));

        mockMvc.perform(post("/contratos/10/cancelar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADO"));
    }

    @Test
    void assinaContrato() throws Exception {
        when(contratoService.assinar(10L, 1L)).thenReturn(contratoDTO(10L, StatusContrato.ASSINADO));

        mockMvc.perform(post("/contratos/10/assinar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSINADO"));
    }

    @Test
    void geraOContratoEDevolveOStatus() throws Exception {
        when(geracaoContratoService.gerar(10L, 1L)).thenReturn(contratoDTO(10L, StatusContrato.GERADO));

        mockMvc.perform(post("/contratos/10/gerar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("GERADO"));
    }

    @Test
    void geracaoComErroMostraOMotivo() throws Exception {
        ContratoDTO comErro = contratoDTO(10L, StatusContrato.ERRO);
        comErro.setMotivoErro("Não foi possível gerar o PDF. Tente novamente.");
        when(geracaoContratoService.gerar(10L, 1L)).thenReturn(comErro);

        mockMvc.perform(post("/contratos/10/gerar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ERRO"))
                .andExpect(jsonPath("$.motivoErro").value("Não foi possível gerar o PDF. Tente novamente."));
    }

    @Test
    void downloadDevolveOLinkTemporario() throws Exception {
        when(geracaoContratoService.baixar(10L, 1L))
                .thenReturn(new LinkDownloadDTO("https://link-temporario", LocalDateTime.of(2026, 9, 29, 15, 10)));

        mockMvc.perform(get("/contratos/10/download"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("https://link-temporario"))
                .andExpect(jsonPath("$.expiraEm").value("2026-09-29T15:10:00"));
    }

    @Test
    void downloadDeContratoAindaNaoGeradoDevolve422() throws Exception {
        when(geracaoContratoService.baixar(10L, 1L))
                .thenThrow(new RegraNegocioException("O PDF deste contrato ainda não está disponível"));

        mockMvc.perform(get("/contratos/10/download"))
                .andExpect(status().isUnprocessableEntity());
    }

    // ---------- helper ----------

    private ContratoDTO contratoDTO(Long id, StatusContrato status) {
        ContratoDTO dto = new ContratoDTO();
        dto.setId(id);
        dto.setTipoContrato("PRESTACAO_SERVICO");
        dto.setStatus(status);
        dto.setClienteId(5L);
        return dto;
    }
}
