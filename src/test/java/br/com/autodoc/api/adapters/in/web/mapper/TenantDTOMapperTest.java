package br.com.autodoc.api.adapters.in.web.mapper;

import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;
import br.com.autodoc.api.adapters.in.web.mapper.TenantDTOMapper;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.junit.jupiter.api.Assertions.*;

class TenantDTOMapperTest {

    TenantDTOMapper tenantDTOMapper = Mappers.getMapper(TenantDTOMapper.class);

    @Test
    void deveConverterDtoParaDominioSemCopiarId(){
        // dado
        var dto = new TenantDTO();
        dto.setNomeFantasia("Tenant 1");
        dto.setId(1L);


        // quando
        var tenant = tenantDTOMapper.toDomain(dto);

        // entao
        assertEquals("Tenant 1", tenant.getNomeFantasia());
        assertNull(tenant.getId());
    }

}