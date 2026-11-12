package br.com.autodoc.api.adapters.in.service;

import br.com.autodoc.api.adapters.in.web.dto.LoginDTO;
import br.com.autodoc.api.adapters.in.web.dto.TokenDTO;

public interface AutenticacaoService {

    TokenDTO autenticar(LoginDTO loginDTO);

}
