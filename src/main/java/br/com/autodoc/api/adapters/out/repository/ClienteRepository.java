package br.com.autodoc.api.adapters.out.repository;

import br.com.autodoc.api.adapters.out.entities.ClienteEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<ClienteEntity, Long> {
}
