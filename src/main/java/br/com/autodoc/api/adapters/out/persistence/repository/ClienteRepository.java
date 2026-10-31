package br.com.autodoc.api.adapters.out.persistence.repository;

import br.com.autodoc.api.adapters.out.persistence.entities.ClienteEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<ClienteEntity, Long> {
}
