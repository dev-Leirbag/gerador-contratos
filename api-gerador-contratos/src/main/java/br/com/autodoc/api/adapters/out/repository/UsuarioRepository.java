package br.com.autodoc.api.adapters.out.repository;

import br.com.autodoc.api.adapters.out.entities.UsuarioEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<UsuarioEntity, Long> {
}
