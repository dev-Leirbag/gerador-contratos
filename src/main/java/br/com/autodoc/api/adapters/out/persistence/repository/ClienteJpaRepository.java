package br.com.autodoc.api.adapters.out.persistence.repository;

import br.com.autodoc.api.adapters.out.persistence.entity.ClienteEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ClienteJpaRepository extends JpaRepository<ClienteEntity, Long> {

    Optional<ClienteEntity> findByIdAndTenantId(Long id, Long tenantId);
    List<ClienteEntity> findAllByIdInAndTenantId(Collection<Long> ids, Long tenantId);
    Optional<ClienteEntity> findByCpfAndTenantId(String cpf, Long tenantId);
    boolean existsByCpfAndTenantId(String cpf, Long tenantId);
    Page<ClienteEntity> findAllByTenantId(Long tenantId, Pageable pageable);
}
