package br.com.autodoc.api.adapters.in.service;

import br.com.autodoc.api.adapters.in.web.dto.ContratoDTO;
import br.com.autodoc.api.application.domain.Pagina;
import br.com.autodoc.api.application.domain.StatusContrato;

import java.util.List;

public interface ContratoService {

    ContratoDTO criar(ContratoDTO contrato, Long tenantId);
    ContratoDTO buscarPorId(Long id, Long tenantId);
    Pagina<ContratoDTO> listar(Long tenantId, StatusContrato statusContrato, Integer pagina, Integer tamanho);
    ContratoDTO cancelar(Long id, Long tenantId);
    ContratoDTO assinar(Long id, byte[] pdfAssinado, Long usuarioId, Long tenantId);
    List<String> tiposDisponiveis();
}
