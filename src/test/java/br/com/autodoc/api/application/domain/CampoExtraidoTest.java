package br.com.autodoc.api.application.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CampoExtraidoTest {

    @Test
    void precisaRevisarComConfiancaBaixaSemValorOuQuandoEObrigatorio() {
        assertFalse(CampoExtraido.de("MARIA", 95).precisaRevisar());
        assertTrue(CampoExtraido.de("MARIA", 89).precisaRevisar());          // abaixo de 90%
        assertTrue(CampoExtraido.vazio().precisaRevisar());                   // sem valor
        assertTrue(CampoExtraido.paraRevisar("ANA", 99).precisaRevisar());    // obrigatório (ex.: nome da mãe)
    }

    @Test
    void entreFrenteEVersoFicaOQueTemValorEDepoisOMaisConfiavel() {
        CampoExtraido vazio = CampoExtraido.vazio();
        CampoExtraido lido = CampoExtraido.de("MARIA", 80);
        CampoExtraido melhor = CampoExtraido.de("MARIA", 95);

        assertEquals(lido, vazio.melhorEntre(lido));
        assertEquals(lido, lido.melhorEntre(vazio));
        assertEquals(melhor, lido.melhorEntre(melhor));
    }
}
