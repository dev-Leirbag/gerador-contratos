package br.com.autodoc.api.adapters.out.ocr;

import br.com.autodoc.api.application.domain.DadosExtraidos;
import br.com.autodoc.api.application.domain.TipoDocumento;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.ExtracaoDocumentoPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * O OCR desligado (app.ocr.provider=nenhum, como nos testes): a aplicação sobe sem a AWS,
 * e quem tentar ler um documento recebe um aviso em vez de gastar crédito.
 */
@Component
@ConditionalOnProperty(name = "app.ocr.provider", havingValue = "nenhum")
public class OcrDesligadoAdapter implements ExtracaoDocumentoPort {

    @Override
    public DadosExtraidos extrair(byte[] imagem, TipoDocumento tipoDocumento) {
        throw new RegraNegocioException("A leitura de documentos está desligada neste ambiente");
    }
}
