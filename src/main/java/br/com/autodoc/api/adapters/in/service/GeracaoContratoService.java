package br.com.autodoc.api.adapters.in.service;

import br.com.autodoc.api.adapters.in.web.dto.ContratoDTO;
import br.com.autodoc.api.adapters.in.web.dto.LinkDownloadDTO;
import br.com.autodoc.api.application.domain.VersaoPdf;

/**
 * A geração do PDF do contrato. Fica separada do ContratoService (que cuida do CRUD) porque depende
 * do gerador de PDF e do armazenamento, e muda por outros motivos.
 */
public interface GeracaoContratoService {

    /** Confere as regras, põe o contrato na fila e responde na hora, com o contrato em GERANDO. */
    ContratoDTO gerar(Long contratoId, Long tenantId);

    /** Gera o PDF de um contrato que saiu da fila. Uma mensagem repetida é ignorada. */
    void processar(Long contratoId, Long tenantId);

    /** Põe em ERRO um contrato que a fila desistiu de processar, para ele não ficar GERANDO para sempre. */
    void registrarFalha(Long contratoId, Long tenantId);

    LinkDownloadDTO baixar(Long contratoId, VersaoPdf versao, Long tenantId);
}
