package br.com.autodoc.api.application.domain;

/**
 * Um campo lido do documento pelo OCR.
 * "revisaoObrigatoria" marca os campos em que a confiança não basta (ex.: o nome da mãe, ver a issue #43).
 */
public record CampoExtraido(String valor, double confianca, boolean revisaoObrigatoria) {

    private static final double CONFIANCA_MINIMA = 90;

    public static CampoExtraido vazio() {
        return new CampoExtraido(null, 0, true);
    }

    public static CampoExtraido de(String valor, double confianca) {
        return new CampoExtraido(valor, confianca, false);
    }

    public static CampoExtraido paraRevisar(String valor, double confianca) {
        return new CampoExtraido(valor, confianca, true);
    }

    public boolean precisaRevisar() {
        return valor == null || confianca < CONFIANCA_MINIMA || revisaoObrigatoria;
    }

    // Frente e verso: fica o campo que tem valor e, entre os dois, o de maior confiança
    public CampoExtraido melhorEntre(CampoExtraido outro) {
        if (valor == null) return outro;
        if (outro.valor == null) return this;
        return outro.confianca > confianca ? outro : this;
    }
}
