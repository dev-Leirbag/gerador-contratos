package br.com.autodoc.api.adapters.in.mapper;

import br.com.autodoc.api.adapters.in.dto.ContratoDTO;
import br.com.autodoc.api.adapters.out.entities.ContratoEntity;
import br.com.autodoc.api.application.domain.Contrato;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ContratoMapper {
    Contrato toDomain(ContratoEntity entity);
    ContratoEntity toEntity(Contrato domain);
    ContratoDTO toDto(Contrato domain);
    Contrato toDomain(ContratoDTO dto);
}