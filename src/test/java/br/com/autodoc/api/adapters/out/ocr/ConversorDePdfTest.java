package br.com.autodoc.api.adapters.out.ocr;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ConversorDePdfTest {

    @Test
    void umPdfViraUmaImagemJpeg() throws IOException {
        byte[] imagem = ConversorDePdf.paraImagem(pdfDeUmaPagina());

        assertEquals((byte) 0xFF, imagem[0]);   // os primeiros bytes de um JPEG
        assertEquals((byte) 0xD8, imagem[1]);
    }

    @Test
    void umaImagemPassaDoJeitoQueVeio() {
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0};

        assertSame(jpeg, ConversorDePdf.paraImagem(jpeg));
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
