package br.com.autodoc.api.application.service;

import br.com.autodoc.api.adapters.in.service.DocumentoService;
import br.com.autodoc.api.adapters.in.web.dto.DadosExtraidosDTO;
import br.com.autodoc.api.application.domain.DadosExtraidos;
import br.com.autodoc.api.application.domain.TipoDocumento;
import br.com.autodoc.api.application.ports.out.ExtracaoDocumentoPort;

/**
 * Lê o documento (frente e, se tiver, verso) e devolve os dados para o usuário conferir. Não salva nada:
 * as imagens só existem durante a requisição (LGPD).
 */
public class DocumentoServiceImpl implements DocumentoService {

    private final ExtracaoDocumentoPort extracaoDocumentoPort;
    private final LimiteDeExtracoes limiteDeExtracoes;

    public DocumentoServiceImpl(ExtracaoDocumentoPort extracaoDocumentoPort, LimiteDeExtracoes limiteDeExtracoes) {
        this.extracaoDocumentoPort = extracaoDocumentoPort;
        this.limiteDeExtracoes = limiteDeExtracoes;
    }

    @Override
    public DadosExtraidosDTO extrair(byte[] frente, byte[] verso, TipoDocumento tipoDocumento, Long tenantId) {
        // 1º: validar os arquivos (de graça, antes de gastar crédito)
        ValidadorDeArquivo.validar(frente);
        if (verso != null) ValidadorDeArquivo.validar(verso);

        // 2º: o limite por empresa (cada lado é uma leitura paga no Textract)
        limiteDeExtracoes.registrarUso(tenantId, verso == null ? 1 : 2);

        // 3º: o OCR, um lado de cada vez, e a junção pela maior confiança
        DadosExtraidos dados = extracaoDocumentoPort.extrair(frente, tipoDocumento);
        if (verso != null) {
            dados = dados.combinar(extracaoDocumentoPort.extrair(verso, tipoDocumento));
        }
        return DadosExtraidosDTO.de(dados);
    }
}
