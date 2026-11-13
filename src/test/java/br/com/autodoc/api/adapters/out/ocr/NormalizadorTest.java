package br.com.autodoc.api.adapters.out.ocr;

import br.com.autodoc.api.application.domain.CampoExtraido;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NormalizadorTest {

    @Test
    void nomeFicaEmMaiusculasSemEspacoDuplicado() {
        assertEquals("MARIA DA SILVA", Normalizador.nome(CampoExtraido.de("  maria   da silva ", 95)).valor());
    }

    @Test
    void cpfFicaSoComNumerosEMantemAConfiancaQuandoEValido() {
        CampoExtraido cpf = Normalizador.cpf(CampoExtraido.de("529.982.247-25", 98));

        assertEquals("52998224725", cpf.valor());
        assertEquals(98, cpf.confianca());
    }

    @Test
    void cpfComDigitoErradoFicaComConfiancaZeroMasComOValorLido() {
        CampoExtraido cpf = Normalizador.cpf(CampoExtraido.de("529.982.247-26", 99));

        assertEquals("52998224726", cpf.valor());   // o usuário vê o que foi lido, para corrigir
        assertEquals(0, cpf.confianca());
        assertTrue(cpf.precisaRevisar());
    }

    @Test
    void orgaoEmissorVemComBarra() {
        assertEquals("SSP/SP", Normalizador.orgao(CampoExtraido.de("SSP-SP", 90)).valor());
        assertEquals("SSP/SP", Normalizador.orgao(CampoExtraido.de("ssp sp", 90)).valor());
    }

    @Test
    void dataVaiParaOFormatoDoSistema() {
        assertEquals("2002-09-17", Normalizador.data(CampoExtraido.de("17/09/2002", 96)).valor());
    }

    @Test
    void dataIlegivelViraCampoVazio() {
        assertNull(Normalizador.data(CampoExtraido.de("17/O9/2OO2", 96)).valor());   // letras "O" no lugar de zeros
        assertNull(Normalizador.data(CampoExtraido.de("31/02/2002", 96)).valor());   // 31 de fevereiro não existe
    }

    @Test
    void campoSemRespostaViraVazio() {
        assertNull(Normalizador.nome(null).valor());
        assertTrue(Normalizador.nome(null).precisaRevisar());
    }
}
