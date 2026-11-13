package br.com.autodoc.api.adapters.in.service;

import br.com.autodoc.api.adapters.in.web.dto.ContratoDTO;
import br.com.autodoc.api.adapters.in.web.dto.LinkDownloadDTO;

/**
 * A geração do PDF do contrato. Fica separada do ContratoService (que cuida do CRUD) porque depende
 * do gerador de PDF e do armazenamento, e muda por outros motivos.
 */
public interface GeracaoContratoService {

    ContratoDTO gerar(Long contratoId, Long tenantId);
    LinkDownloadDTO baixar(Long contratoId, Long tenantId);
}
