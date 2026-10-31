package br.com.autodoc.api.adapters.out.persistence.mapper;

import br.com.autodoc.api.adapters.out.persistence.entity.TenantEntity;
import br.com.autodoc.api.application.domain.Tenant;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface TenantEntityMapper {

    //Dominio <> Entity

    Tenant toDomain(TenantEntity tenantEntity);

    @Mapping(target = "criadoEm", ignore = true)  //Quem preenche é o banco de dados
    @Mapping(target = "atualizadoEm", ignore = true)  //Quem preenche é o banco de dados
    TenantEntity toEntity(Tenant tenant);
}
