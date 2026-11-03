package br.com.autodoc.api.adapters.out.persistence.service;

import br.com.autodoc.api.adapters.out.persistence.entity.TenantEntity;
import br.com.autodoc.api.adapters.out.persistence.mapper.TenantEntityMapper;
import br.com.autodoc.api.adapters.out.persistence.repository.TenantJpaRepository;
import br.com.autodoc.api.application.domain.Tenant;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class TenantPersistenceAdapter implements TenantRepositoryPort {

    private final TenantJpaRepository tenantJpaRepository;
    private final TenantEntityMapper tenantEntityMapper;

    @Override
    public Tenant salvar(Tenant tenant) {
        TenantEntity tenantEntity = tenantJpaRepository.save(tenantEntityMapper.toEntity(tenant));
        return tenantEntityMapper.toDomain(tenantEntity);
    }

    @Override
    public Optional<Tenant> buscarPorId(Long id) {
        return tenantJpaRepository.findById(id)
                .map(tenantEntityMapper::toDomain);
    }

    @Override
    public boolean existeCnpj(String cnpj) {
        return tenantJpaRepository.existsByCnpj(cnpj);
    }
}
