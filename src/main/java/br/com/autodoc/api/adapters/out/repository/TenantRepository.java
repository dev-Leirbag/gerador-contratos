package br.com.autodoc.api.adapters.out.repository;

import br.com.autodoc.api.adapters.out.entities.TenantEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantRepository extends JpaRepository<TenantEntity, Long> {
}
