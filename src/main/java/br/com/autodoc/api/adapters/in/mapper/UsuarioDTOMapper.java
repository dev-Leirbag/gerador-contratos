package br.com.autodoc.api.adapters.in.mapper;

import br.com.autodoc.api.adapters.in.dto.UsuarioDTO;
import br.com.autodoc.api.application.domain.Usuario;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface UsuarioDTOMapper {

    //DTO <> Dominio

    @Mapping(target = "senha", ignore = true) //A senha não é retornada no DTO
    @Mapping(target = "hash", ignore = true)
    UsuarioDTO toDto(Usuario usuario);

    @Mapping(target = "tenantId", ignore = true) //O tentant vem do token
    Usuario toDomain(UsuarioDTO usuarioDTO);
}
