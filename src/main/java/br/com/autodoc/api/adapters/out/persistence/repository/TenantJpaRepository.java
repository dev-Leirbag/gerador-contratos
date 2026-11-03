package br.com.autodoc.api.adapters.out.persistence.repository;

import br.com.autodoc.api.adapters.out.persistence.entity.TenantEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TenantJpaRepository extends JpaRepository<TenantEntity, Long> {

    Optional<TenantEntity> findById(Long id);
    boolean existsByCnpj(String cnpj);

}
