package br.com.autodoc.api.adapters.out.persistence.repository;

import br.com.autodoc.api.adapters.out.persistence.entities.TenantEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantRepository extends JpaRepository<TenantEntity, Long> {
}
