package br.com.autodoc.api.adapters.out.ocr;

import br.com.autodoc.api.application.domain.CampoExtraido;
import br.com.autodoc.api.application.domain.DadosExtraidos;
import br.com.autodoc.api.application.domain.TipoDocumento;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.ExtracaoDocumentoPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.textract.TextractClient;
import software.amazon.awssdk.services.textract.model.AnalyzeDocumentRequest;
import software.amazon.awssdk.services.textract.model.AnalyzeDocumentResponse;
import software.amazon.awssdk.services.textract.model.Block;
import software.amazon.awssdk.services.textract.model.BlockType;
import software.amazon.awssdk.services.textract.model.Document;
import software.amazon.awssdk.services.textract.model.FeatureType;
import software.amazon.awssdk.services.textract.model.QueriesConfig;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Lê UM lado do documento com o Amazon Textract (AnalyzeDocument + Consultas), pela decisão do spike (issue #43).
 */
@Component
@ConditionalOnProperty(name = "app.ocr.provider", havingValue = "aws")
public class TextractOcrAdapter implements ExtracaoDocumentoPort {

    // Abaixo disso a foto está ilegível: melhor pedir outra do que devolver campos vazios
    private static final int MINIMO_DE_LINHAS_LIDAS = 5;

    private final TextractClient textractClient;
    private final Clock clock;

    public TextractOcrAdapter(TextractClient textractClient, Clock clock) {
        this.textractClient = textractClient;
        this.clock = clock;
    }

    @Override
    public DadosExtraidos extrair(byte[] imagem, TipoDocumento tipoDocumento) {
        AnalyzeDocumentResponse resposta = textractClient.analyzeDocument(AnalyzeDocumentRequest.builder()
                .document(Document.builder().bytes(SdkBytes.fromByteArray(ConversorDePdf.paraImagem(imagem))).build())
                .featureTypes(FeatureType.QUERIES)
                .queriesConfig(QueriesConfig.builder().queries(Perguntas.para(tipoDocumento)).build())
                .build());

        List<Block> linhas = resposta.blocks().stream().filter(bloco -> bloco.blockType() == BlockType.LINE).toList();
        if (linhas.size() < MINIMO_DE_LINHAS_LIDAS) {
            throw new RegraNegocioException("Não foi possível ler o documento. Tire outra foto com o documento "
                    + "inteiro no quadro, sem reflexo e com boa luz.");
        }

        Map<String, CampoExtraido> respostas = RespostasDoTextract.porAlias(resposta);
        DadosExtraidos dados = new DadosExtraidos(
                Normalizador.nome(respostas.get(Perguntas.NOME)),
                Normalizador.cpf(respostas.get(Perguntas.CPF)),            // também confere o dígito verificador
                Normalizador.rg(respostas.get(Perguntas.RG)),
                Normalizador.orgao(respostas.get(Perguntas.ORGAO)),
                Normalizador.data(respostas.get(Perguntas.NASCIMENTO)),
                Normalizador.data(respostas.get(Perguntas.EMISSAO)),
                Normalizador.data(respostas.get(Perguntas.VALIDADE)),      // vazio no RG: ele não tem validade
                LeitorDeFiliacao.nomeDaMae(linhas),                        // pela posição, sempre para revisão
                Normalizador.nome(respostas.get(Perguntas.NATURALIDADE)));

        return ConferenciaDeDatas.conferir(dados, LocalDate.now(clock));
    }
}
