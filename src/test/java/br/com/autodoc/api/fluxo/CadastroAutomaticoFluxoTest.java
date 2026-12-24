package br.com.autodoc.api.fluxo;

import br.com.autodoc.api.TesteIntegracaoBase;
import br.com.autodoc.api.adapters.in.service.TenantService;
import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;
import br.com.autodoc.api.application.domain.CampoExtraido;
import br.com.autodoc.api.application.domain.DadosExtraidos;
import br.com.autodoc.api.application.ports.out.ExtracaoDocumentoPort;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Do documento ao contrato, pelo HTTP e com o banco de verdade. Só o OCR é falso (o Textract é pago).
 */
@AutoConfigureMockMvc
@Transactional       // desfaz os dados no fim de cada teste (o CNPJ é UNIQUE)
class CadastroAutomaticoFluxoTest extends TesteIntegracaoBase {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    TenantService tenantService;

    @MockitoBean
    ExtracaoDocumentoPort extracaoDocumentoPort;

    RequestPostProcessor operador;

    @BeforeEach
    void setUp() {
        TenantDTO empresa = new TenantDTO();
        empresa.setNomeFantasia("Empresa Teste");
        empresa.setCnpj("11222333000181");
        empresa.setAtivo(true);
        Long empresaId = tenantService.cadastrar(empresa).getId();
        operador = jwt().jwt(token -> token.claim("tenantId", empresaId))
                .authorities(new SimpleGrantedAuthority("ROLE_OPERADOR"));
    }

    @Test
    void cadastraPeloDocumentoEOContratoSoSaiDepoisDeConferirONomeDaMae() throws Exception {
        when(extracaoDocumentoPort.extrair(any(), any())).thenReturn(rgLido(98));

        String resposta = enviarDocumento()
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nomeCompleto").value("MARIA DA SILVA"))
                .andExpect(jsonPath("$.nomeMaeConferido").value(false))
                .andReturn().getResponse().getContentAsString();
        Integer clienteId = JsonPath.read(resposta, "$.id");

        criarContrato(clienteId)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value("Confira o nome da mãe do cliente antes de gerar o contrato"));

        mockMvc.perform(patch("/clientes/{id}/conferir-nome-mae", clienteId).with(operador)
                        .contentType(APPLICATION_JSON).content("{ \"nomeMae\": \"ANA DE SOUZA SILVA\" }"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeMae").value("ANA DE SOUZA SILVA"))
                .andExpect(jsonPath("$.nomeMaeConferido").value(true));

        criarContrato(clienteId).andExpect(status().isCreated());
    }

    @Test
    void comAlgoAConferirDevolve422ComOsDadosENaoSalvaNada() throws Exception {
        when(extracaoDocumentoPort.extrair(any(), any())).thenReturn(rgLido(80));      // o CPF com pouca confiança

        enviarDocumento()
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.title").value("Revisão necessária"))
                .andExpect(jsonPath("$.camposParaRevisar.length()").value(1))
                .andExpect(jsonPath("$.camposParaRevisar[0]").value("cpf"))
                .andExpect(jsonPath("$.dadosLidos.nomeCompleto.valor").value("MARIA DA SILVA"))
                .andExpect(jsonPath("$.dadosLidos.cpf.revisar").value(true));

        mockMvc.perform(get("/clientes").with(operador)).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void conferirSemONomeDevolve400() throws Exception {
        mockMvc.perform(patch("/clientes/1/conferir-nome-mae").with(operador)
                        .contentType(APPLICATION_JSON).content("{ \"nomeMae\": \" \" }"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[0].campo").value("nomeMae"));
    }

    // ---------- helpers ----------

    private ResultActions enviarDocumento() throws Exception {
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0};
        return mockMvc.perform(multipart("/clientes/a-partir-do-documento")
                .file(new MockMultipartFile("frente", "frente.jpg", "image/jpeg", jpeg))
                .param("tipo", "RG").with(operador));
    }

    private ResultActions criarContrato(Integer clienteId) throws Exception {
        return mockMvc.perform(post("/contratos").with(operador).contentType(APPLICATION_JSON)
                .content("{ \"tipoContrato\": \"PRESTACAO_SERVICO\", \"clienteId\": %d }".formatted(clienteId)));
    }

    private DadosExtraidos rgLido(double confiancaDoCpf) {
        return new DadosExtraidos(CampoExtraido.de("MARIA DA SILVA", 98), CampoExtraido.de("52998224725", confiancaDoCpf),
                CampoExtraido.de("1234567", 98), CampoExtraido.de("SSP/SP", 98),
                CampoExtraido.de("1990-05-21", 98), CampoExtraido.de("2020-01-01", 98), CampoExtraido.vazio(),
                CampoExtraido.paraRevisar("ANA DA SILVA", 98), CampoExtraido.de("SAO PAULO - SP", 98));
    }
}
