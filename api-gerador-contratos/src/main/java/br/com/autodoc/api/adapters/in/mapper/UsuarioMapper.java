package br.com.autodoc.api.adapters.in.mapper;

import br.com.autodoc.api.adapters.in.dto.UsuarioDTO;
import br.com.autodoc.api.adapters.out.entities.UsuarioEntity;
import br.com.autodoc.api.application.domain.Usuario;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UsuarioMapper {
    Usuario toDomain(UsuarioEntity entity);
    UsuarioEntity toEntity(Usuario domain);
    UsuarioDTO toDto(Usuario domain);
    Usuario toDomain(UsuarioDTO dto);
}