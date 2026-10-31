package br.com.autodoc.api.adapters.out.repository;

import br.com.autodoc.api.adapters.out.entities.ContratoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContratoRepository extends JpaRepository<ContratoEntity, Long> {
}
