package br.com.autodoc.api.adapters.out.pdf;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Formata os dados do jeito que aparecem no contrato.
 */
final class Formatador {

    private static final DateTimeFormatter DATA_POR_EXTENSO =
            DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR"));

    private Formatador() {}   // classe só com métodos estáticos: ninguém dá "new"

    static String cpf(String cpf) {      // "12345678909" → "123.456.789-09"
        return cpf.replaceAll("(\\d{3})(\\d{3})(\\d{3})(\\d{2})", "$1.$2.$3-$4");
    }

    static String cnpj(String cnpj) {    // "12345678000190" → "12.345.678/0001-90"
        return cnpj.replaceAll("(\\d{2})(\\d{3})(\\d{3})(\\d{4})(\\d{2})", "$1.$2.$3/$4-$5");
    }

    static String dataPorExtenso(LocalDate data) {   // → "29 de setembro de 2026"
        return data.format(DATA_POR_EXTENSO);
    }
}
