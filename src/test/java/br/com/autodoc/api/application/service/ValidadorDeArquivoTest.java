package br.com.autodoc.api.application.service;

import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class ValidadorDeArquivoTest {

    byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0};
    byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
    byte[] pdf = {'%', 'P', 'D', 'F', '-', '1', '.', '7'};

    @Test
    void jpegPngEPdfVerdadeirosPassam() {
        assertDoesNotThrow(() -> ValidadorDeArquivo.validar(jpeg));
        assertDoesNotThrow(() -> ValidadorDeArquivo.validar(png));
        assertDoesNotThrow(() -> ValidadorDeArquivo.validar(pdf));
    }

    @Test
    void arquivoVazioERecusado() {
        RegraNegocioException exception = assertThrows(RegraNegocioException.class,
                () -> ValidadorDeArquivo.validar(new byte[0]));

        assertEquals("Envie um arquivo", exception.getMessage());
    }

    @Test
    void arquivoMaiorQue5MbERecusado() {
        byte[] grande = Arrays.copyOf(jpeg, 5 * 1024 * 1024 + 1);   // começa como JPEG, mas passa de 5 MB

        RegraNegocioException exception = assertThrows(RegraNegocioException.class,
                () -> ValidadorDeArquivo.validar(grande));

        assertEquals("O arquivo pode ter no máximo 5 MB", exception.getMessage());
    }

    @Test
    void arquivoComExactos5MbPassa() {
        assertDoesNotThrow(() -> ValidadorDeArquivo.validar(Arrays.copyOf(jpeg, 5 * 1024 * 1024)));
    }

    @Test
    void falsoJpgERecusadoPeloConteudo() {
        byte[] textoRenomeadoParaJpg = "isto é um texto, não uma foto".getBytes();

        RegraNegocioException exception = assertThrows(RegraNegocioException.class,
                () -> ValidadorDeArquivo.validar(textoRenomeadoParaJpg));

        assertEquals("Formato não suportado. Envie JPG, PNG ou PDF", exception.getMessage());
    }

    @Test
    void arquivoComMenosDe4BytesERecusadoSemErroDeIndice() {
        assertThrows(RegraNegocioException.class, () -> ValidadorDeArquivo.validar(new byte[]{1}));
    }

    // ---------- o PDF assinado ----------

    @Test
    void pdfAssinadoDeAte10MbPassa() {
        assertDoesNotThrow(() -> ValidadorDeArquivo.validarPdfAssinado(Arrays.copyOf(pdf, 10 * 1024 * 1024)));
    }

    @Test
    void pdfAssinadoMaiorQue10MbVazioOuDeOutroFormatoERecusado() {
        assertThrows(RegraNegocioException.class,
                () -> ValidadorDeArquivo.validarPdfAssinado(Arrays.copyOf(pdf, 10 * 1024 * 1024 + 1)));
        assertThrows(RegraNegocioException.class, () -> ValidadorDeArquivo.validarPdfAssinado(new byte[0]));
        assertThrows(RegraNegocioException.class, () -> ValidadorDeArquivo.validarPdfAssinado(jpeg));   // uma foto não serve
    }
}
