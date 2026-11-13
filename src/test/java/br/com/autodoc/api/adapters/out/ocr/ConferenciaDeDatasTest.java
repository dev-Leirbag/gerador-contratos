package br.com.autodoc.api.adapters.out.ocr;

import br.com.autodoc.api.application.domain.CampoExtraido;
import br.com.autodoc.api.application.domain.DadosExtraidos;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ConferenciaDeDatasTest {

    LocalDate hoje = LocalDate.of(2026, 9, 29);

    @Test
    void datasQueFazemSentidoContinuamComAConfianca() {
        DadosExtraidos dados = ConferenciaDeDatas.conferir(comDatas("1990-05-21", "2019-09-18"), hoje);

        assertEquals(96, dados.dataNascimento().confianca());
        assertEquals(97, dados.dataEmissao().confianca());
    }

    @Test
    void dataNoFuturoVaiParaRevisao() {
        DadosExtraidos dados = ConferenciaDeDatas.conferir(comDatas("2090-05-21", "2019-09-18"), hoje);

        assertTrue(dados.dataNascimento().precisaRevisar());
        assertEquals("2090-05-21", dados.dataNascimento().valor());   // o valor lido continua lá
    }

    @Test
    void expedicaoAntesDoNascimentoMandaAsDuasParaRevisao() {
        // a troca que o OCR fez no spike: as datas lidas trocadas de lugar
        DadosExtraidos dados = ConferenciaDeDatas.conferir(comDatas("2019-09-18", "1990-05-21"), hoje);

        assertTrue(dados.dataNascimento().precisaRevisar());
        assertTrue(dados.dataEmissao().precisaRevisar());
    }

    // helper: um DadosExtraidos só com o nascimento (96%) e a expedição (97%)
    private DadosExtraidos comDatas(String nascimento, String emissao) {
        CampoExtraido vazio = CampoExtraido.vazio();
        return new DadosExtraidos(vazio, vazio, vazio, vazio,
                CampoExtraido.de(nascimento, 96), CampoExtraido.de(emissao, 97), vazio, vazio, vazio);
    }
}
