package br.com.autodoc.api.adapters.in.controller;

import br.com.autodoc.api.adapters.in.service.DocumentoService;
import br.com.autodoc.api.adapters.in.web.dto.CampoDTO;
import br.com.autodoc.api.adapters.in.web.dto.DadosExtraidosDTO;
import br.com.autodoc.api.application.domain.TipoDocumento;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.TenantAtualPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DocumentoController.class)
@AutoConfigureMockMvc(addFilters = false)   // desliga o Spring Security neste teste
class DocumentoControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    DocumentoService documentoService;

    @MockitoBean
    TenantAtualPort tenantAtualPort;

    byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0};
    MockMultipartFile frente = new MockMultipartFile("frente", "frente.jpg", "image/jpeg", jpeg);
    MockMultipartFile verso = new MockMultipartFile("verso", "verso.jpg", "image/jpeg", jpeg);

    @BeforeEach
    void setUp() {
        when(tenantAtualPort.tenantId()).thenReturn(1L);
    }

    @Test
    void frenteEVersoDevolvem200ComOsCampos() throws Exception {
        when(documentoService.extrair(any(), any(), eq(TipoDocumento.RG), eq(1L))).thenReturn(dadosLidos());

        mockMvc.perform(multipart("/documentos/extracao").file(frente).file(verso).param("tipo", "RG"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeCompleto.valor").value("MARIA DA SILVA"))
                .andExpect(jsonPath("$.nomeCompleto.confianca").value(98.5))
                .andExpect(jsonPath("$.nomeCompleto.revisar").value(false))
                .andExpect(jsonPath("$.nomeMae.revisar").value(true));
    }

    @Test
    void semOVersoOServiceRecebeNull() throws Exception {
        when(documentoService.extrair(any(), isNull(), eq(TipoDocumento.CNH), eq(1L))).thenReturn(dadosLidos());

        mockMvc.perform(multipart("/documentos/extracao").file(frente).param("tipo", "CNH"))
                .andExpect(status().isOk());

        verify(documentoService).extrair(eq(jpeg), isNull(), eq(TipoDocumento.CNH), eq(1L));
    }

    @Test
    void semAFrenteDevolve400() throws Exception {
        mockMvc.perform(multipart("/documentos/extracao").file(verso).param("tipo", "RG"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(documentoService);
    }

    @Test
    void tipoDeDocumentoInvalidoDevolve400() throws Exception {
        mockMvc.perform(multipart("/documentos/extracao").file(frente).param("tipo", "PASSAPORTE"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(documentoService);
    }

    @Test
    void arquivoRecusadoPeloServiceDevolve422() throws Exception {
        when(documentoService.extrair(any(), any(), any(), any()))
                .thenThrow(new RegraNegocioException("Formato não suportado. Envie JPG, PNG ou PDF"));

        mockMvc.perform(multipart("/documentos/extracao").file(frente).param("tipo", "RG"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Formato não suportado. Envie JPG, PNG ou PDF"));
    }

    // ---------- helper ----------

    private DadosExtraidosDTO dadosLidos() {
        CampoDTO vazio = new CampoDTO(null, 0, true);
        return new DadosExtraidosDTO(new CampoDTO("MARIA DA SILVA", 98.5, false), vazio, vazio, vazio,
                vazio, vazio, vazio, new CampoDTO("ANA DA SILVA", 96.0, true), vazio);
    }
}
