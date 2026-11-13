package br.com.autodoc.api.adapters.in.web.dto;

import br.com.autodoc.api.application.domain.DadosExtraidos;

// Os dados lidos do documento, para o front preencher o formulário do cliente (nada é salvo)
public record DadosExtraidosDTO(CampoDTO nomeCompleto, CampoDTO cpf, CampoDTO rg, CampoDTO orgaoEmissor,
                                CampoDTO dataNascimento, CampoDTO dataEmissao, CampoDTO dataValidade,
                                CampoDTO nomeMae, CampoDTO naturalidade) {

    public static DadosExtraidosDTO de(DadosExtraidos dados) {
        return new DadosExtraidosDTO(
                CampoDTO.de(dados.nomeCompleto()), CampoDTO.de(dados.cpf()), CampoDTO.de(dados.rg()),
                CampoDTO.de(dados.orgaoEmissor()), CampoDTO.de(dados.dataNascimento()), CampoDTO.de(dados.dataEmissao()),
                CampoDTO.de(dados.dataValidade()), CampoDTO.de(dados.nomeMae()), CampoDTO.de(dados.naturalidade()));
    }
}
