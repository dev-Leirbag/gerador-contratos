package br.com.autodoc.api.adapters.out.ocr;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * O spike (issue #43) mostrou que o Textract não leu NADA de um RG digital em PDF: a imagem fica guardada
 * dentro do PDF. Por isso, antes do OCR, a primeira página do PDF vira uma imagem JPEG.
 */
final class ConversorDePdf {

    private static final float RESOLUCAO = 300;   // DPI: boa para o OCR e ainda dentro do limite de tamanho do Textract

    private ConversorDePdf() {}

    static byte[] paraImagem(byte[] arquivo) {
        if (!ehPdf(arquivo)) {
            return arquivo;   // já é uma imagem (JPG ou PNG)
        }
        try (PDDocument documento = Loader.loadPDF(arquivo)) {
            BufferedImage pagina = new PDFRenderer(documento).renderImageWithDPI(0, RESOLUCAO, ImageType.RGB);
            ByteArrayOutputStream imagem = new ByteArrayOutputStream();
            ImageIO.write(pagina, "jpg", imagem);
            return imagem.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível converter o PDF em imagem", e);
        }
    }

    private static boolean ehPdf(byte[] arquivo) {
        return arquivo.length >= 4 && arquivo[0] == '%' && arquivo[1] == 'P' && arquivo[2] == 'D' && arquivo[3] == 'F';
    }
}
