package br.com.autodoc.api.adapters.in.web.mapper;

import br.com.autodoc.api.adapters.in.web.mapper.UsuarioDTOMapper;
import br.com.autodoc.api.application.domain.Usuario;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class UsuarioDTOMapperTest {

    UsuarioDTOMapper usuarioDTOMapper = Mappers.getMapper(UsuarioDTOMapper.class);

    @Test
    void deveConverterDomainParaDtoSemCopiarSenha(){
        // dado
        var usuario = new Usuario();
        usuario.setNome("João da Silva");
        usuario.setEmail("joao.silva@example.com");
        usuario.setSenha("senha123");

        // quando
        var dto = usuarioDTOMapper.toDto(usuario);

        // entao
        assertEquals("João da Silva", dto.getNome());
        assertEquals("joao.silva@example.com", dto.getEmail());
        assertNull(dto.getSenha());
    }

}