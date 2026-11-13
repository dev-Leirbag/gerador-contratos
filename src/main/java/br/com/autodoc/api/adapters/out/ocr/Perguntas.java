package br.com.autodoc.api.adapters.out.ocr;

import br.com.autodoc.api.application.domain.TipoDocumento;
import software.amazon.awssdk.services.textract.model.Query;

import java.util.ArrayList;
import java.util.List;

/**
 * As perguntas feitas ao Textract: a melhor de cada campo, pelo resultado do spike (issue #43).
 * - Pelo rótulo impresso (NOME, REGISTRO GERAL) funcionou melhor em inglês.
 * - Datas, órgão e naturalidade funcionaram melhor em português, SEM acento (o Textract não aceita acento).
 * - O nome da mãe não é pergunta: é lido pela posição (LeitorDeFiliacao).
 */
final class Perguntas {

    static final String NOME = "NOME";
    static final String CPF = "CPF";
    static final String RG = "RG";
    static final String ORGAO = "ORGAO";
    static final String NASCIMENTO = "NASCIMENTO";
    static final String EMISSAO = "EMISSAO";
    static final String VALIDADE = "VALIDADE";
    static final String NATURALIDADE = "NATURALIDADE";

    private Perguntas() {}

    static List<Query> para(TipoDocumento tipoDocumento) {
        List<Query> perguntas = new ArrayList<>(List.of(
                pergunta("What is the NOME?", NOME),
                pergunta("What is the CPF number?", CPF),
                pergunta("What is the REGISTRO GERAL?", RG),
                pergunta("Qual e o orgao emissor?", ORGAO),
                pergunta("Qual e a data de nascimento?", NASCIMENTO),
                pergunta("Qual e a data de expedicao?", EMISSAO),
                pergunta("Qual e a naturalidade?", NATURALIDADE)));
        // Só a CNH tem validade. No RG, a pergunta devolve a data de expedição com 99% de confiança (spike).
        if (tipoDocumento == TipoDocumento.CNH) {
            perguntas.add(pergunta("Qual e a data de validade?", VALIDADE));
        }
        return perguntas;
    }

    private static Query pergunta(String texto, String alias) {
        return Query.builder().text(texto).alias(alias).build();
    }
}
