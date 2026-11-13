package br.com.autodoc.api.adapters.out.ocr;

import br.com.autodoc.api.application.domain.TipoDocumento;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Sem a leitura em si: ela precisa do Tesseract instalado na máquina, e o CI não tem.
 */
class TesseractOcrAdapterTest {

    @TempDir
    Path pastaSemOIdioma;      // uma pasta tessdata vazia, como se o Tesseract não estivesse instalado

    @Test
    void fotoPequenaEAumentadaEViraTonsDeCinza() {
        BufferedImage foto = new BufferedImage(800, 500, BufferedImage.TYPE_INT_RGB);

        BufferedImage preparada = TesseractOcrAdapter.preprocessar(foto);

        assertEquals(1600, preparada.getWidth());
        assertEquals(1000, preparada.getHeight());
        assertEquals(BufferedImage.TYPE_BYTE_GRAY, preparada.getType());
    }

    @Test
    void fotoGrandeNaoEAumentada() {
        // uma foto de celular já é grande: aumentar só gastaria memória
        BufferedImage foto = new BufferedImage(4000, 3000, BufferedImage.TYPE_INT_RGB);

        BufferedImage preparada = TesseractOcrAdapter.preprocessar(foto);

        assertEquals(4000, preparada.getWidth());
        assertEquals(BufferedImage.TYPE_BYTE_GRAY, preparada.getType());
    }

    @Test
    void imagemQueNaoAbreEErroDeQuemEnviou() {
        TesseractOcrAdapter adapter = new TesseractOcrAdapter(pastaSemOIdioma.toString(), Clock.systemUTC());
        byte[] soOComecoDeUmJpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0};

        RegraNegocioException exception = assertThrows(RegraNegocioException.class,
                () -> adapter.extrair(soOComecoDeUmJpeg, TipoDocumento.RG));

        assertEquals("Não foi possível abrir a imagem. Envie JPG, PNG ou PDF", exception.getMessage());
    }

    @Test
    void semOTesseractInstaladoOErroDizOQueFalta() throws IOException {
        TesseractOcrAdapter adapter = new TesseractOcrAdapter(pastaSemOIdioma.toString(), Clock.systemUTC());

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> adapter.extrair(jpegDeVerdade(), TipoDocumento.RG));

        assertTrue(exception.getMessage().startsWith("Tesseract não encontrado"));
    }

    private byte[] jpegDeVerdade() throws IOException {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(100, 50, BufferedImage.TYPE_INT_RGB), "jpg", saida);
        return saida.toByteArray();
    }
}
