package br.com.autodoc.api.adapters.in.service;

import br.com.autodoc.api.adapters.in.web.dto.UsuarioDTO;
import br.com.autodoc.api.application.domain.Pagina;

public interface UsuarioService {

    UsuarioDTO cadastrar(UsuarioDTO usuario, Long tenantId);
    Pagina<UsuarioDTO> listar(Long tenantId, Integer pagina, Integer tamanho);
}
