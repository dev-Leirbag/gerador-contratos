package br.com.autodoc.api.adapters.out.persistence.mapper;

import br.com.autodoc.api.application.domain.Contrato;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ContratoEntityMapperTest {

    ContratoEntityMapper entityMapper = Mappers.getMapper(ContratoEntityMapper.class);

    @Test
    void deveConverterContratoEntityParaContratoSemOsCamposDeAuditoria() {

        // dado
        var domain = new Contrato();
        domain.setTipoContrato("Contrato de Teste");

        // quando
        var entity = entityMapper.toEntity(domain);

        // então
        assertEquals("Contrato de Teste", domain.getTipoContrato());
        assertNull(entity.getCriadoEm());
        assertNull(entity.getAtualizadoEm());

    }

}