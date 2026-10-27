package br.com.autodoc.api.adapters.in.mapper;

import br.com.autodoc.api.adapters.in.dto.TenantDTO;
import br.com.autodoc.api.adapters.out.entities.TenantEntity;
import br.com.autodoc.api.application.domain.Tenant;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface TenantMapper {
    Tenant toDomain(TenantEntity entity);
    TenantEntity toEntity(Tenant domain);
    TenantDTO toDto(Tenant domain);
    Tenant toDomain(TenantDTO dto);
}