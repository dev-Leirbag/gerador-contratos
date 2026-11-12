package br.com.autodoc.api.adapters.in.service;

import br.com.autodoc.api.adapters.in.web.dto.UsuarioDTO;

public interface UsuarioService {

    UsuarioDTO cadastrar(UsuarioDTO usuario, Long tenantId);
}
