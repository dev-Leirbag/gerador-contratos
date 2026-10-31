package br.com.autodoc.api.adapters.in.mapper;

import br.com.autodoc.api.adapters.in.dto.ClienteDTO;
import br.com.autodoc.api.application.domain.Cliente;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ClienteDTOMapper {

    //DTO <> Dominio
    ClienteDTO toDto(Cliente cliente);

    @Mapping(target = "tenantId", ignore = true) //O tentant vem do token
    Cliente toDomain(ClienteDTO clienteDTO);
}
