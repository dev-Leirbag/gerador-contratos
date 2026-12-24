package br.com.autodoc.api.application.domain;

import java.util.ArrayList;
import java.util.List;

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

    // Os campos que impedem o cadastro automático (lista vazia = dá para confiar na leitura).
    // O nome da mãe SEMPRE vem para revisão, então aqui ele só conta quando não foi lido: a conferência fica para depois.
    public List<String> camposParaRevisarNoCadastroAutomatico(TipoDocumento tipoDocumento) {
        List<String> campos = new ArrayList<>();
        if (naoServe(nomeCompleto, 255)) campos.add("nomeCompleto");
        if (naoServe(cpf, 11)) campos.add("cpf");
        if (naoServe(rg, 20)) campos.add("rg");
        if (naoServe(orgaoEmissor, 20)) campos.add("orgaoEmissor");
        if (naoServe(dataNascimento, 10)) campos.add("dataNascimento");
        if (naoServe(dataEmissao, 10)) campos.add("dataEmissao");

        // O RG não tem validade. A CNH tem: sem ela, uma CNH vencida passaria como se nunca vencesse
        boolean validadeObrigatoria = tipoDocumento == TipoDocumento.CNH;
        if ((validadeObrigatoria || dataValidade.valor() != null) && naoServe(dataValidade, 10)) campos.add("dataValidade");

        if (nomeMae.valor() == null || nomeMae.valor().length() > 255) campos.add("nomeMae");
        if (naoServe(naturalidade, 100)) campos.add("naturalidade");
        return campos;
    }

    // O tamanho máximo é o da coluna no banco: um texto maior que ela precisa ser abreviado pelo usuário
    private static boolean naoServe(CampoExtraido campo, int tamanhoMaximo) {
        return campo.precisaRevisar() || campo.valor().length() > tamanhoMaximo;
    }
}
