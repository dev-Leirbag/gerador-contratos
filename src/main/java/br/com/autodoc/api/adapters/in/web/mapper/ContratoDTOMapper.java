package br.com.autodoc.api.adapters.in.web.mapper;

import br.com.autodoc.api.adapters.in.web.dto.ContratoDTO;
import br.com.autodoc.api.application.domain.Contrato;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ContratoDTOMapper {

    //DTO <> Dominio

    ContratoDTO toDto(Contrato contrato);

    @Mapping(target = "tenantId", ignore = true) //O tentant vem do token
    @Mapping(target = "status", ignore = true) //O status é definido pelo sistema
    @Mapping(target = "chavePdf", ignore = true) //A chave do pdf é gerada pelo sistema
    @Mapping(target = "motivoErro", ignore = true) //O motivo do erro é definido pelo sistema
    Contrato toDomain(ContratoDTO contratoDTO);
}
