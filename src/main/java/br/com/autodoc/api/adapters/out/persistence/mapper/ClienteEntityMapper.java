package br.com.autodoc.api.adapters.out.persistence.mapper;

import br.com.autodoc.api.adapters.out.persistence.entity.ClienteEntity;
import br.com.autodoc.api.application.domain.Cliente;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ClienteEntityMapper {

    //Dominio <> Entity

    Cliente toDomain(ClienteEntity clienteEntity);

    @Mapping(target = "criadoEm", ignore = true)  //Quem preenche é o banco de dados
    @Mapping(target = "atualizadoEm", ignore = true)  //Quem preenche é o banco de dados
    ClienteEntity toEntity(Cliente cliente);

}
