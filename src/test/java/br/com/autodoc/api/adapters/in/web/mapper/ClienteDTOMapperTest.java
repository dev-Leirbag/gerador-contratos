package br.com.autodoc.api.adapters.in.web.mapper;

import br.com.autodoc.api.adapters.in.web.dto.ClienteDTO;
import br.com.autodoc.api.adapters.in.web.mapper.ClienteDTOMapper;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ClienteDTOMapperTest {

    ClienteDTOMapper clienteDTOMapper = Mappers.getMapper(ClienteDTOMapper.class);

    @Test
    void deveConverterDtoParaDominioSemCopiarTentant(){
        // dado
        var dto = new ClienteDTO();
        dto.setNomeCompleto("Maria Silva");
        dto.setCpf("12345678909");

        // quando
        var cliente = clienteDTOMapper.toDomain(dto);

        // entao
        assertEquals("Maria Silva", cliente.getNomeCompleto());
        assertNull(cliente.getTenantId());
    }
}