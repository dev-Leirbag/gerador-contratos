package br.com.autodoc.api.adapters.in.web.mapper;

import br.com.autodoc.api.adapters.in.web.dto.ContratoDTO;
import br.com.autodoc.api.adapters.in.web.mapper.ContratoDTOMapper;
import br.com.autodoc.api.application.domain.StatusContrato;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ContratoDTOMapperTest {

    ContratoDTOMapper contratoDTOMapper = Mappers.getMapper(ContratoDTOMapper.class);

    @Test
    void deveConverterDtoParaDominioSemCopiarTenantStatusChavePdfMotivoErro(){

        // dado
        var dto = new ContratoDTO();
        dto.setTipoContrato("tipo-contrato");
        dto.setStatus(StatusContrato.PENDENTE);


        // quando
        var contrato = contratoDTOMapper.toDomain(dto);

        // entao
        assertEquals("tipo-contrato", contrato.getTipoContrato());
        assertNull(contrato.getTenantId());
        assertNull(contrato.getStatus());
        assertNull(contrato.getChavePdf());
        assertNull(contrato.getMotivoErro());
    }

}