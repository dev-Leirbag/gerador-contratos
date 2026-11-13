package br.com.autodoc.api.adapters.out.ocr;

import br.com.autodoc.api.application.domain.CampoExtraido;
import br.com.autodoc.api.application.domain.DadosExtraidos;

import java.time.LocalDate;

/**
 * As datas precisam fazer sentido: nascimento e expedição não podem estar no futuro, e a expedição não pode
 * ser antes do nascimento. Se não fizerem, a confiança vira 0 (vai para revisão), mas o valor lido fica.
 * No spike, o OCR trocou datas com confiança de 99%: a confiança sozinha não protege.
 */
final class ConferenciaDeDatas {

    private ConferenciaDeDatas() {}

    static DadosExtraidos conferir(DadosExtraidos dados, LocalDate hoje) {
        LocalDate nascimento = data(dados.dataNascimento());
        LocalDate emissao = data(dados.dataEmissao());

        boolean nascimentoInvalido = nascimento != null && nascimento.isAfter(hoje);
        boolean emissaoInvalida = emissao != null && emissao.isAfter(hoje);
        boolean ordemInvalida = nascimento != null && emissao != null && emissao.isBefore(nascimento);

        return new DadosExtraidos(
                dados.nomeCompleto(), dados.cpf(), dados.rg(), dados.orgaoEmissor(),
                nascimentoInvalido || ordemInvalida ? semConfianca(dados.dataNascimento()) : dados.dataNascimento(),
                emissaoInvalida || ordemInvalida ? semConfianca(dados.dataEmissao()) : dados.dataEmissao(),
                dados.dataValidade(), dados.nomeMae(), dados.naturalidade());
    }

    // As datas já vêm normalizadas pelo Normalizador (yyyy-MM-dd)
    private static LocalDate data(CampoExtraido campo) {
        return campo.valor() == null ? null : LocalDate.parse(campo.valor());
    }

    private static CampoExtraido semConfianca(CampoExtraido campo) {
        return new CampoExtraido(campo.valor(), 0, campo.revisaoObrigatoria());
    }
}
