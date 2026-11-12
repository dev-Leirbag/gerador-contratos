package br.com.autodoc.api.application.ports.out;

import br.com.autodoc.api.application.domain.Usuario;

public interface GeradorTokenPort {

    String gerar(Usuario usuario);

}
