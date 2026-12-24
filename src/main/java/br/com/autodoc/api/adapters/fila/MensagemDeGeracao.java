package br.com.autodoc.api.adapters.fila;

/**
 * O recado que vai na fila: só ids, nenhum dado pessoal (LGPD). A empresa vai junto porque o consumidor não tem token.
 * Fica fora de adapters.in e de adapters.out porque os dois lados usam: um publica e o outro consome.
 */
public record MensagemDeGeracao(Long contratoId, Long tenantId) {

    public static final String FILA = "contratos.geracao";
    // A "fila de mensagens mortas" (DLQ): para onde vai a mensagem que falhou em todas as tentativas
    public static final String FILA_DE_FALHAS = "contratos.geracao.falhas";
}
