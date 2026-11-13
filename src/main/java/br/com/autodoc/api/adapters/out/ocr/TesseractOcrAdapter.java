package br.com.autodoc.api.adapters.out.ocr;

import br.com.autodoc.api.application.domain.DadosExtraidos;
import br.com.autodoc.api.application.domain.TipoDocumento;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.ExtracaoDocumentoPort;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.RescaleOp;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;

/**
 * OCR gratuito com o Tesseract instalado na máquina (app.ocr.provider=tesseract). Lê o texto corrido da foto,
 * e o ParserDeDocumento acha os campos nele. A precisão é menor que a do Textract: tudo vai para revisão.
 */
@Component
@ConditionalOnProperty(name = "app.ocr.provider", havingValue = "tesseract")
public class TesseractOcrAdapter implements ExtracaoDocumentoPort {

    // Fotos menores que isso são aumentadas 2x: o Tesseract lê melhor letras maiores
    private static final int LARGURA_PARA_AUMENTAR = 2000;

    private final String pastaTessdata;
    private final Clock clock;

    public TesseractOcrAdapter(@Value("${app.ocr.tesseract.tessdata}") String pastaTessdata, Clock clock) {
        this.pastaTessdata = pastaTessdata;
        this.clock = clock;
    }

    @Override
    public DadosExtraidos extrair(byte[] imagem, TipoDocumento tipoDocumento) {
        // Um Tesseract por leitura: ele não pode ser usado por duas requisições ao mesmo tempo
        Tesseract tesseract = new Tesseract();
        tesseract.setDatapath(pastaTessdata);
        tesseract.setLanguage("por");

        BufferedImage lida = abrir(imagem);
        exigirTesseractInstalado();
        try {
            String texto = tesseract.doOCR(preprocessar(lida));

            DadosExtraidos dados = ParserDeDocumento.extrairCampos(texto, tipoDocumento);
            return ConferenciaDeDatas.conferir(dados, LocalDate.now(clock));
        } catch (TesseractException e) {     // é uma exceção "checked": convertemos para uma comum
            throw new IllegalStateException("Falha ao ler o documento com o Tesseract", e);
        }
    }

    // Uma imagem corrompida (ou que só começa como JPEG) é erro de quem enviou: 422, e não 500
    private BufferedImage abrir(byte[] imagem) {
        try {
            BufferedImage lida = ImageIO.read(new ByteArrayInputStream(ConversorDePdf.paraImagem(imagem)));
            if (lida != null) return lida;
        } catch (IOException | RuntimeException e) {
            // cai na mensagem abaixo
        }
        throw new RegraNegocioException("Não foi possível abrir a imagem. Envie JPG, PNG ou PDF");
    }

    // Sem o Tesseract, o erro do Tess4J não diz o que fazer. Para quem usa a API continua sendo um 500
    // (é configuração do servidor), mas o log explica o que falta.
    private void exigirTesseractInstalado() {
        if (!Files.exists(Path.of(pastaTessdata, "por.traineddata"))) {
            throw new IllegalStateException("Tesseract não encontrado: instale o Tesseract com o idioma português "
                    + "e confira a pasta em TESSERACT_TESSDATA (hoje: " + pastaTessdata + ")");
        }
    }

    // Melhora bastante a leitura de fotos de celular
    static BufferedImage preprocessar(BufferedImage original) {
        int fator = original.getWidth() < LARGURA_PARA_AUMENTAR ? 2 : 1;                     // 1. aumentar a foto pequena
        int largura = original.getWidth() * fator;
        int altura = original.getHeight() * fator;
        BufferedImage cinza = new BufferedImage(largura, altura, BufferedImage.TYPE_BYTE_GRAY);   // 2. tons de cinza
        Graphics2D g = cinza.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(original, 0, 0, largura, altura, null);                                    // desenhar já aumenta e converte
        g.dispose();
        new RescaleOp(1.3f, -20f, null).filter(cinza, cinza);                                  // 3. contraste
        return cinza;
    }
}
