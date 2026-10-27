package br.com.autodoc.api.adapters.in.mapper;

import br.com.autodoc.api.adapters.in.dto.ClienteDTO;
import br.com.autodoc.api.adapters.out.entities.ClienteEntity;
import br.com.autodoc.api.application.domain.Cliente;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ClienteMapper {

    Cliente toEntity(ClienteEntity clienteEntity);

    ClienteEntity toEntity(Cliente cliente);

    Cliente toDTO(ClienteDTO clienteResponseDTO);

}
