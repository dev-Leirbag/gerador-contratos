package br.com.autodoc.api.adapters.out.persistence.repository;

import br.com.autodoc.api.adapters.out.persistence.entity.TenantEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantRepository extends JpaRepository<TenantEntity, Long> {
}
