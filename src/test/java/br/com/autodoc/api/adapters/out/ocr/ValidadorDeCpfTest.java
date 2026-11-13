package br.com.autodoc.api.adapters.out.ocr;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValidadorDeCpfTest {

    @Test
    void cpfComDigitosCertosEValido() {
        assertTrue(ValidadorDeCpf.valido("52998224725"));
    }

    @Test
    void umNumeroLidoErradoReprovaNoDigitoVerificador() {
        assertFalse(ValidadorDeCpf.valido("52998224726"));   // último dígito
        assertFalse(ValidadorDeCpf.valido("52998824725"));   // um 2 lido como 8 no meio
    }

    @Test
    void numerosRepetidosEPedacosNaoValem() {
        assertFalse(ValidadorDeCpf.valido("11111111111"));
        assertFalse(ValidadorDeCpf.valido("5299822472"));    // 10 dígitos
        assertFalse(ValidadorDeCpf.valido(null));
    }
}
