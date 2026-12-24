package br.com.autodoc.api.application.domain.exceptions;

import br.com.autodoc.api.application.domain.DadosExtraidos;

import java.util.List;

/**
 * O documento foi lido, mas não dá para cadastrar o cliente sem uma pessoa conferir.
 * Carrega os dados lidos, para o usuário não precisar enviar (e pagar) a leitura de novo.
 */
public class RevisaoNecessariaException extends RuntimeException {

    private final transient DadosExtraidos dadosLidos;
    private final List<String> camposParaRevisar;

    public RevisaoNecessariaException(DadosExtraidos dadosLidos, List<String> camposParaRevisar) {
        super("Confira os campos antes de cadastrar");     // sem os dados na mensagem: ela pode ir para o log (LGPD)
        this.dadosLidos = dadosLidos;
        this.camposParaRevisar = camposParaRevisar;
    }

    public DadosExtraidos getDadosLidos() {
        return dadosLidos;
    }

    public List<String> getCamposParaRevisar() {
        return camposParaRevisar;
    }
}
