package br.com.autodoc.api.adapters.out;

import br.com.autodoc.api.adapters.out.mapper.UsuarioEntityMapper;
import br.com.autodoc.api.application.domain.Usuario;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class UsuarioEntityMapperTest {

    UsuarioEntityMapper usuarioEntityMapper = Mappers.getMapper(UsuarioEntityMapper.class);

    @Test
    void deveConverterUsuarioParaUsuarioEntitySemOsCamposDeAuditoria() {

        // dado
        var domain = new Usuario();
        domain.setNome("Usuario de Teste");

        // quando
        var entity = usuarioEntityMapper.toEntity(domain);

        // então
        assertEquals("Usuario de Teste", entity.getNome());
        assertNull(entity.getCriadoEm());
        assertNull(entity.getAtualizadoEm());

    }


}