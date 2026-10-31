package br.com.autodoc.api.adapters.in.web.mapper;

import br.com.autodoc.api.adapters.in.web.dto.UsuarioDTO;
import br.com.autodoc.api.application.domain.Usuario;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface UsuarioDTOMapper {

    //DTO <> Dominio

    @Mapping(target = "senha", ignore = true) //A senha não é retornada no DTO
    UsuarioDTO toDto(Usuario usuario);

    @Mapping(target = "tenantId", ignore = true) //O tentant vem do token
    Usuario toDomain(UsuarioDTO usuarioDTO);
}
