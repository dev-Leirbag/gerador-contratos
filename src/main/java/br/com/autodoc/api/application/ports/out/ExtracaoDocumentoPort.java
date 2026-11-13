package br.com.autodoc.api.application.ports.out;

import br.com.autodoc.api.application.domain.DadosExtraidos;
import br.com.autodoc.api.application.domain.TipoDocumento;

public interface ExtracaoDocumentoPort {

    // Lê UMA imagem (um lado do documento). Frente e verso são duas chamadas, combinadas com DadosExtraidos.combinar
    DadosExtraidos extrair(byte[] imagem, TipoDocumento tipoDocumento);

}
