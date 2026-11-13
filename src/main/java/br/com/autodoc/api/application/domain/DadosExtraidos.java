package br.com.autodoc.api.application.domain;

/**
 * Os campos do cliente lidos de um lado do documento (frente ou verso).
 */
public record DadosExtraidos(
        CampoExtraido nomeCompleto, CampoExtraido cpf, CampoExtraido rg, CampoExtraido orgaoEmissor,
        CampoExtraido dataNascimento, CampoExtraido dataEmissao, CampoExtraido dataValidade,
        CampoExtraido nomeMae, CampoExtraido naturalidade) {

    // Junta o resultado da frente com o do verso, campo a campo, pela maior confiança
    public DadosExtraidos combinar(DadosExtraidos outro) {
        return new DadosExtraidos(
                nomeCompleto.melhorEntre(outro.nomeCompleto), cpf.melhorEntre(outro.cpf),
                rg.melhorEntre(outro.rg), orgaoEmissor.melhorEntre(outro.orgaoEmissor),
                dataNascimento.melhorEntre(outro.dataNascimento), dataEmissao.melhorEntre(outro.dataEmissao),
                dataValidade.melhorEntre(outro.dataValidade), nomeMae.melhorEntre(outro.nomeMae),
                naturalidade.melhorEntre(outro.naturalidade));
    }
}
