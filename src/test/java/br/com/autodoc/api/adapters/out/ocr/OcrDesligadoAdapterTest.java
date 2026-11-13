package br.com.autodoc.api.adapters.out.ocr;

import br.com.autodoc.api.application.domain.TipoDocumento;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OcrDesligadoAdapterTest {

    @Test
    void avisaQueALeituraEstaDesligada() {
        OcrDesligadoAdapter adapter = new OcrDesligadoAdapter();

        RegraNegocioException exception = assertThrows(RegraNegocioException.class,
                () -> adapter.extrair(new byte[]{1}, TipoDocumento.RG));

        assertEquals("A leitura de documentos está desligada neste ambiente", exception.getMessage());
    }
}
