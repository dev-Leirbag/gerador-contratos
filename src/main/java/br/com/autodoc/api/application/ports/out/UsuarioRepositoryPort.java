package br.com.autodoc.api.application.ports.out;

import br.com.autodoc.api.application.domain.Pagina;
import br.com.autodoc.api.application.domain.Usuario;

import java.util.Optional;

public interface UsuarioRepositoryPort {

    Usuario salvar(Usuario usuario);
    Optional<Usuario> buscarPorEmail(String email);
    Optional<Usuario> buscarPorId(Long id);
    boolean existeEmail(String email);
    Pagina<Usuario> listar(Long tenantId, int pagina, int tamanho);

}
