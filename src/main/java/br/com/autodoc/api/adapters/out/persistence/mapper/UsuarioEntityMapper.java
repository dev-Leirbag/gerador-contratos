package br.com.autodoc.api.adapters.out.persistence.mapper;

import br.com.autodoc.api.adapters.out.persistence.entity.UsuarioEntity;
import br.com.autodoc.api.application.domain.Usuario;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface UsuarioEntityMapper {

    //Dominio <> Entity

    Usuario toDomain(UsuarioEntity usuarioEntity);

    @Mapping(target = "criadoEm", ignore = true)  //Quem preenche é o banco de dados
    @Mapping(target = "atualizadoEm", ignore = true)  //Quem preenche é o banco de dados
    UsuarioEntity toEntity(Usuario usuario);



}
