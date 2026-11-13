package br.com.autodoc.api.adapters.out.ocr;

import br.com.autodoc.api.application.domain.CampoExtraido;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.function.UnaryOperator;

/**
 * Deixa cada valor lido pelo OCR no formato que o sistema usa.
 * Se a normalização falhar (ex.: uma data ilegível), o campo vira vazio, e vai para revisão.
 */
final class Normalizador {

    private static final DateTimeFormatter DATA_DO_DOCUMENTO =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private Normalizador() {}

    static CampoExtraido nome(CampoExtraido bruto) {
        return aplicar(bruto, Normalizador::textoDeNome);
    }

    // "  maria   da silva " → "MARIA DA SILVA"
    static String textoDeNome(String texto) {
        return texto.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }

    // "538.276.328-38" → "53827632838". Se os dígitos verificadores não fecharem, a confiança vira 0 (revisar),
    // mas o valor fica, para o usuário ver o que foi lido.
    static CampoExtraido cpf(CampoExtraido bruto) {
        CampoExtraido normalizado = aplicar(bruto, texto -> texto.replaceAll("\\D", ""));
        if (normalizado.valor() == null || ValidadorDeCpf.valido(normalizado.valor())) {
            return normalizado;
        }
        return CampoExtraido.de(normalizado.valor(), 0);
    }

    static CampoExtraido rg(CampoExtraido bruto) {
        return aplicar(bruto, texto -> texto.replaceAll("\\s+", "").toUpperCase(Locale.ROOT));
    }

    // "SSP-SP" → "SSP/SP"
    static CampoExtraido orgao(CampoExtraido bruto) {
        return aplicar(bruto, texto -> texto.toUpperCase(Locale.ROOT)
                .replaceAll("[\\s\\-]+", "/")
                .replaceAll("[^A-Z/]", ""));
    }

    // "17/09/2002" → "2002-09-17"
    static CampoExtraido data(CampoExtraido bruto) {
        return aplicar(bruto, texto -> LocalDate.parse(texto.trim(), DATA_DO_DOCUMENTO).toString());
    }

    private static CampoExtraido aplicar(CampoExtraido bruto, UnaryOperator<String> regra) {
        if (bruto == null || bruto.valor() == null || bruto.valor().isBlank()) {
            return CampoExtraido.vazio();
        }
        try {
            return new CampoExtraido(regra.apply(bruto.valor()), bruto.confianca(), bruto.revisaoObrigatoria());
        } catch (DateTimeParseException e) {
            return CampoExtraido.vazio();
        }
    }
}
