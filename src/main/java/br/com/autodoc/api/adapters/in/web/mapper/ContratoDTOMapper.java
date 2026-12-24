package br.com.autodoc.api.adapters.in.web.mapper;

import br.com.autodoc.api.adapters.in.web.dto.ContratoDTO;
import br.com.autodoc.api.application.domain.Contrato;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ContratoDTOMapper {

    //DTO <> Dominio

    @Mapping(target = "clienteNome", ignore = true) //O contrato só tem o id do cliente: quem preenche o nome é o service
    @Mapping(target = "assinadoPor", ignore = true) //O contrato só tem o id de quem assinou: o service preenche o nome
    ContratoDTO toDto(Contrato contrato);

    @Mapping(target = "tenantId", ignore = true) //O tentant vem do token
    @Mapping(target = "status", ignore = true) //O status é definido pelo sistema
    @Mapping(target = "chavePdf", ignore = true) //A chave do pdf é gerada pelo sistema
    @Mapping(target = "motivoErro", ignore = true) //O motivo do erro é definido pelo sistema
    @Mapping(target = "chavePdfAssinado", ignore = true) //A prova da assinatura é toda do sistema
    @Mapping(target = "hashPdfOriginal", ignore = true)
    @Mapping(target = "hashPdfAssinado", ignore = true)
    @Mapping(target = "assinadoEm", ignore = true)
    @Mapping(target = "assinadoPor", ignore = true)
    Contrato toDomain(ContratoDTO contratoDTO);
}
