package br.com.autodoc.api.adapters.out.persistence.mapper;

import br.com.autodoc.api.adapters.out.persistence.entity.ContratoEntity;
import br.com.autodoc.api.application.domain.Contrato;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ContratoEntityMapper {

    //Dominio <> Entity

    Contrato toDomain(ContratoEntity contratoEntity);

    @Mapping(target = "criadoEm", ignore = true)  //Quem preenche é o banco de dados
    @Mapping(target = "atualizadoEm", ignore = true)  //Quem preenche é o banco de dados
    ContratoEntity toEntity(Contrato contrato);

}


