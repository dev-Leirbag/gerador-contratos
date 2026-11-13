package br.com.autodoc.api.adapters.out.ocr;

import br.com.autodoc.api.application.domain.CampoExtraido;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LeitorDeFiliacaoTest {

    @Test
    void aMaeEOSegundoNomeDaFiliacao() {
        BlocosDoTextract blocos = new BlocosDoTextract()
                .linha("FILIAÇÃO", 0.30f, 0.20f)
                .linha("NOME DO PAI", 0.34f, 0.20f)
                .linha("NOME DA MAE", 0.40f, 0.20f)
                .linha("DATA NASCIMENTO", 0.46f, 0.20f);

        CampoExtraido mae = LeitorDeFiliacao.nomeDaMae(blocos.linhas());

        assertEquals("NOME DA MAE", mae.valor());
        assertTrue(mae.precisaRevisar());   // sempre para revisão, mesmo com 99% de confiança
    }

    @Test
    void ignoraOTextoDeOutraColunaNaMesmaAltura() {
        BlocosDoTextract blocos = new BlocosDoTextract()
                .linha("FILIAÇÃO", 0.30f, 0.20f)
                .linha("NOME DO PAI", 0.34f, 0.20f)
                .linha("POLEGAR DIREITO", 0.36f, 0.70f)   // outro campo, do lado: não é filiação
                .linha("NOME DA MAE", 0.40f, 0.20f)
                .linha("DATA NASCIMENTO", 0.46f, 0.20f);

        assertEquals("NOME DA MAE", LeitorDeFiliacao.nomeDaMae(blocos.linhas()).valor());
    }

    @Test
    void comUmNomeSoNaoDaParaSaberSeEAMae() {
        BlocosDoTextract blocos = new BlocosDoTextract()
                .linha("FILIAÇÃO", 0.30f, 0.20f)
                .linha("ANA DA SILVA", 0.34f, 0.20f)
                .linha("DATA NASCIMENTO", 0.46f, 0.20f);

        CampoExtraido mae = LeitorDeFiliacao.nomeDaMae(blocos.linhas());

        assertNull(mae.valor());
        assertTrue(mae.precisaRevisar());
    }

    @Test
    void semORotuloDaFiliacaoOCampoFicaVazio() {
        BlocosDoTextract blocos = new BlocosDoTextract().linha("CARTEIRA NACIONAL DE HABILITACAO", 0.1f, 0.1f);

        assertNull(LeitorDeFiliacao.nomeDaMae(blocos.linhas()).valor());
    }
}
