package br.com.autodoc.api.adapters.out.ocr;

import br.com.autodoc.api.application.domain.DadosExtraidos;
import br.com.autodoc.api.application.domain.TipoDocumento;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.textract.TextractClient;
import software.amazon.awssdk.services.textract.model.AnalyzeDocumentRequest;
import software.amazon.awssdk.services.textract.model.Query;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * O TextractClient é um mock: os testes nunca chamam a AWS (nem gastam crédito).
 */
class TextractOcrAdapterTest {

    TextractClient textractClient = mock(TextractClient.class);
    Clock hoje = Clock.fixed(Instant.parse("2026-09-29T12:00:00Z"), ZoneOffset.UTC);
    TextractOcrAdapter adapter = new TextractOcrAdapter(textractClient, hoje);

    byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0};

    @Test
    void leOsCamposDoRgNormalizadosEComAConfianca() {
        when(textractClient.analyzeDocument(any(AnalyzeDocumentRequest.class))).thenReturn(rgDeExemplo().resposta());

        DadosExtraidos dados = adapter.extrair(jpeg, TipoDocumento.RG);

        assertEquals("MARIA DA SILVA", dados.nomeCompleto().valor());
        assertEquals("52998224725", dados.cpf().valor());           // só números
        assertEquals("12.345.678-9", dados.rg().valor());
        assertEquals("SSP/SP", dados.orgaoEmissor().valor());        // "SSP-SP" → "SSP/SP"
        assertEquals("1990-05-21", dados.dataNascimento().valor());   // "21/05/1990" → ISO
        assertEquals("2019-09-18", dados.dataEmissao().valor());
        assertEquals("SAO PAULO - SP", dados.naturalidade().valor());
        assertEquals("ANA DA SILVA", dados.nomeMae().valor());        // o segundo nome da filiação
        assertFalse(dados.cpf().precisaRevisar());                    // 98%: não precisa revisar
        assertTrue(dados.nomeMae().precisaRevisar());                  // sempre para revisão
        assertNull(dados.dataValidade().valor());                       // o RG não tem validade
    }

    @Test
    void cpfComDigitoErradoVaiParaRevisaoMesmoComConfiancaAlta() {
        BlocosDoTextract blocos = rgDeExemplo().resposta(Perguntas.CPF, "529.982.247-26", 99f);   // último dígito errado
        when(textractClient.analyzeDocument(any(AnalyzeDocumentRequest.class))).thenReturn(blocos.resposta());

        DadosExtraidos dados = adapter.extrair(jpeg, TipoDocumento.RG);

        assertTrue(dados.cpf().precisaRevisar());
    }

    @Test
    void fotoIlegivelPedeOutraFoto() {
        BlocosDoTextract quaseNada = new BlocosDoTextract().linha("REPUBLICA", 0.1f, 0.1f).linha("BRASIL", 0.2f, 0.1f);
        when(textractClient.analyzeDocument(any(AnalyzeDocumentRequest.class))).thenReturn(quaseNada.resposta());

        RegraNegocioException exception = assertThrows(RegraNegocioException.class,
                () -> adapter.extrair(jpeg, TipoDocumento.RG));

        assertTrue(exception.getMessage().startsWith("Não foi possível ler o documento"));
    }

    @Test
    void noRgNaoPerguntaAValidadeENaCnhPergunta() {
        when(textractClient.analyzeDocument(any(AnalyzeDocumentRequest.class))).thenReturn(rgDeExemplo().resposta());

        adapter.extrair(jpeg, TipoDocumento.RG);
        adapter.extrair(jpeg, TipoDocumento.CNH);

        ArgumentCaptor<AnalyzeDocumentRequest> pedidos = ArgumentCaptor.forClass(AnalyzeDocumentRequest.class);
        verify(textractClient, times(2)).analyzeDocument(pedidos.capture());
        assertFalse(aliases(pedidos.getAllValues().get(0)).contains(Perguntas.VALIDADE));   // RG
        assertTrue(aliases(pedidos.getAllValues().get(1)).contains(Perguntas.VALIDADE));    // CNH
    }

    @Test
    void oPdfEConvertidoEmImagemAntesDeIrParaOTextract() throws IOException {
        when(textractClient.analyzeDocument(any(AnalyzeDocumentRequest.class))).thenReturn(rgDeExemplo().resposta());

        adapter.extrair(pdfDeUmaPagina(), TipoDocumento.RG);

        ArgumentCaptor<AnalyzeDocumentRequest> pedido = ArgumentCaptor.forClass(AnalyzeDocumentRequest.class);
        verify(textractClient).analyzeDocument(pedido.capture());
        byte[] enviado = pedido.getValue().document().bytes().asByteArray();
        assertEquals((byte) 0xFF, enviado[0]);   // começa como JPEG, e não como "%PDF"
        assertEquals((byte) 0xD8, enviado[1]);
    }

    // ---------- helpers ----------

    // Um RG lido: as respostas das Consultas e as linhas da filiação com a posição
    private BlocosDoTextract rgDeExemplo() {
        return new BlocosDoTextract()
                .resposta(Perguntas.NOME, "Maria da Silva", 95f)
                .resposta(Perguntas.CPF, "529.982.247-25", 98f)
                .resposta(Perguntas.RG, "12.345.678-9", 97f)
                .resposta(Perguntas.ORGAO, "SSP-SP", 92f)
                .resposta(Perguntas.NASCIMENTO, "21/05/1990", 96f)
                .resposta(Perguntas.EMISSAO, "18/09/2019", 97f)
                .resposta(Perguntas.NATURALIDADE, "Sao Paulo - SP", 91f)
                .linha("FILIAÇÃO", 0.30f, 0.20f)
                .linha("JOSE DA SILVA", 0.34f, 0.20f)
                .linha("ANA DA SILVA", 0.40f, 0.20f)
                .linha("DATA NASCIMENTO", 0.46f, 0.20f)
                .linhasDeEnchimento(5);
    }

    private java.util.List<String> aliases(AnalyzeDocumentRequest pedido) {
        return pedido.queriesConfig().queries().stream().map(Query::alias).toList();
    }

    private byte[] pdfDeUmaPagina() throws IOException {
        try (PDDocument documento = new PDDocument()) {
            documento.addPage(new PDPage());
            ByteArrayOutputStream saida = new ByteArrayOutputStream();
            documento.save(saida);
            return saida.toByteArray();
        }
    }
}
