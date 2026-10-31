package br.com.autodoc.api.adapters.out;

import br.com.autodoc.api.adapters.out.mapper.ClienteEntityMapper;
import br.com.autodoc.api.application.domain.Cliente;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ClienteEntityMapperTest {

    ClienteEntityMapper clienteEntityMapper = Mappers.getMapper(ClienteEntityMapper.class);

    @Test
    void deveConverterClienteParaClienteEntitySemOsCamposDeAuditoria() {

        // dado
        var domain = new Cliente();
        domain.setNomeCompleto("João da Silva");

        // quando
        var entity = clienteEntityMapper.toEntity(domain);

        // então
        assertEquals("João da Silva", entity.getNomeCompleto());
        assertNull(entity.getCriadoEm());
        assertNull(entity.getAtualizadoEm());

    }

}