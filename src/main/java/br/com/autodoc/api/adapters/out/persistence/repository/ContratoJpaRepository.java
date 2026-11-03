package br.com.autodoc.api.adapters.out.persistence.repository;

import br.com.autodoc.api.adapters.out.persistence.entity.ContratoEntity;
import br.com.autodoc.api.application.domain.StatusContrato;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ContratoJpaRepository extends JpaRepository<ContratoEntity, Long> {

    Optional<ContratoEntity> findByIdAndTenantId(Long id, Long tenantId);
    Page<ContratoEntity> findAllByTenantId(Long tenantId, Pageable pageable);
    Page<ContratoEntity> findAllByTenantIdAndStatus(Long tenantId, StatusContrato status, Pageable pageable);


}
