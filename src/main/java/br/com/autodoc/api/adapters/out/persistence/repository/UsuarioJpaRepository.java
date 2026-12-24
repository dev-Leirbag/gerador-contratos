package br.com.autodoc.api.adapters.out.persistence.repository;

import java.util.Collection;
import java.util.List;
import br.com.autodoc.api.adapters.out.persistence.entity.UsuarioEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioJpaRepository extends JpaRepository<UsuarioEntity, Long> {

    Optional<UsuarioEntity> findByEmail(String email);
    List<UsuarioEntity> findAllByIdInAndTenantId(Collection<Long> ids, Long tenantId);
    boolean existsByEmail(String email);
    Page<UsuarioEntity> findAllByTenantId(Long tenantId, Pageable pageable);

}
