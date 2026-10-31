package br.com.autodoc.api.adapters.out;

import br.com.autodoc.api.adapters.out.mapper.TenantEntityMapper;
import br.com.autodoc.api.application.domain.Tenant;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TenantEntityMapperTest {

    TenantEntityMapper tenantEntityMapper = Mappers.getMapper(TenantEntityMapper.class);

    @Test
    void deveConverterTenantParaTenantEntitySemOsCamposDeAuditoria() {

        // dado
        var domain = new Tenant();
        domain.setNomeFantasia("Tenant de Teste");

        // quando
        var entity = tenantEntityMapper.toEntity(domain);

        // então
        assertEquals("Tenant de Teste", entity.getNomeFantasia());
        assertNull(entity.getCriadoEm());
        assertNull(entity.getAtualizadoEm());

    }

}