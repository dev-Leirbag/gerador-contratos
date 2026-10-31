package br.com.autodoc.api.adapters.in.web.mapper;

import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;
import br.com.autodoc.api.application.domain.Tenant;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface TenantDTOMapper {

    //DTO <> Dominio

    TenantDTO toDto(Tenant tenant);

    @Mapping(target = "id", ignore = true) //O tentant vem do token
    Tenant toDomain(TenantDTO tenantDTO);
}
