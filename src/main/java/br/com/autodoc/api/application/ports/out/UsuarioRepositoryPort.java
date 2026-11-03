package br.com.autodoc.api.application.ports.out;

import br.com.autodoc.api.application.domain.Usuario;

import java.util.Optional;

public interface UsuarioRepositoryPort {

    Usuario salvar(Usuario usuario);
    Optional<Usuario> buscarPorEmail(String email);
    boolean existeEmail(String email);

}
