package br.com.autodoc.api.adapters.out.ocr;

import br.com.autodoc.api.application.domain.CampoExtraido;
import br.com.autodoc.api.application.domain.DadosExtraidos;
import br.com.autodoc.api.application.domain.TipoDocumento;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Acha os campos no texto corrido que o Tesseract devolve, pelos rótulos impressos no documento
 * ("NOME", "FILIAÇÃO", "DATA DE NASCIMENTO"...) e por expressões regulares.
 *
 * O Tesseract não dá nota por campo: todos saem com a mesma confiança, abaixo de 90, então o front
 * pede para o usuário revisar tudo.
 */
final class ParserDeDocumento {

    static final double CONFIANCA_FIXA = 80;
    private static final int MINIMO_DE_LINHAS_LIDAS = 5;

    static final Pattern CPF = Pattern.compile("\\d{3}\\.?\\d{3}\\.?\\d{3}-?\\d{2}");
    static final Pattern DATA = Pattern.compile("\\d{2}/\\d{2}/\\d{4}");
    // O número do RG: dígitos com pontos e traço, e o último pode ser X (ex.: 12.345.678-X)
    private static final Pattern NUMERO_DO_RG = Pattern.compile("\\d[\\d.\\-]*[\\dXx]");
    // O órgão emissor e a UF (ex.: "SSP/SP", "SSP-SP", "DETRAN SP")
    private static final Pattern ORGAO = Pattern.compile(
            "\\b(SSP|SESP|SDS|SEJUSP|SSPDS|PC|IGP|IIRGD|DIC|DETRAN|DGPC)\\s*[-/ ]\\s*([A-Z]{2})\\b");
    // Um nome de pessoa: só letras e espaços, com pelo menos duas palavras
    private static final Pattern NOME_DE_PESSOA = Pattern.compile("\\p{L}+(\\s+\\p{L}+)+");

    private ParserDeDocumento() {
    }

    static DadosExtraidos extrairCampos(String texto, TipoDocumento tipoDocumento) {
        List<String> linhas = texto.lines()
                .map(linha -> Normalizer.normalize(linha.trim(), Normalizer.Form.NFC))
                .filter(linha -> !linha.isBlank())
                .toList();
        if (linhas.size() < MINIMO_DE_LINHAS_LIDAS) {
            throw new RegraNegocioException("Não foi possível ler o documento. Tire outra foto com o documento "
                    + "inteiro no quadro, sem reflexo e com boa luz.");
        }

        return new DadosExtraidos(
                Normalizador.nome(bruto(valorDoRotulo(linhas, "NOME"))),
                Normalizador.cpf(bruto(primeiro(CPF, texto))),
                Normalizador.rg(bruto(numeroDoRg(linhas))),
                Normalizador.orgao(bruto(orgaoEmissor(texto))),
                Normalizador.data(bruto(dataDoRotulo(linhas, "NASC"))),
                Normalizador.data(bruto(dataDoRotulo(linhas, "EXPEDI", "EMISS"))),
                tipoDocumento == TipoDocumento.CNH
                        ? Normalizador.data(bruto(dataDoRotulo(linhas, "VALIDADE")))
                        : CampoExtraido.vazio(),                                   // o RG não tem validade
                nomeDaMae(linhas),
                Normalizador.nome(bruto(semDatas(valorDoRotulo(linhas, "NATURALIDADE")))));
    }

    // ---------- os campos ----------

    // A filiação lista o pai e depois a mãe (como no spike da issue #43): a mãe é o SEGUNDO nome.
    // Com um nome só não dá para saber de quem é, então o campo fica vazio. Sempre vai para revisão.
    private static CampoExtraido nomeDaMae(List<String> linhas) {
        int rotulo = indiceDoRotulo(linhas, "FILIA");
        if (rotulo < 0) return CampoExtraido.vazio();

        List<String> nomes = new ArrayList<>();
        for (int i = rotulo + 1; i < linhas.size() && nomes.size() < 2; i++) {
            if (!NOME_DE_PESSOA.matcher(linhas.get(i)).matches() || ehRotulo(linhas.get(i))) break;
            nomes.add(linhas.get(i));
        }
        if (nomes.size() < 2) return CampoExtraido.vazio();
        return CampoExtraido.paraRevisar(Normalizador.textoDeNome(nomes.get(1)), CONFIANCA_FIXA);
    }

    // No RG o número fica em "REGISTRO GERAL"; na CNH, em "DOC. IDENTIDADE". Ele está na mesma linha
    // do rótulo ou na de baixo
    private static String numeroDoRg(List<String> linhas) {
        for (String rotulo : List.of("REGISTRO GERAL", "DOC")) {
            int i = indiceDoRotulo(linhas, rotulo);
            if (i < 0) continue;
            String naLinha = primeiro(NUMERO_DO_RG, linhas.get(i).substring(rotulo.length()));
            if (naLinha != null) return naLinha;
            if (i + 1 < linhas.size()) return primeiro(NUMERO_DO_RG, linhas.get(i + 1));
        }
        return null;
    }

    private static String orgaoEmissor(String texto) {
        Matcher m = ORGAO.matcher(texto.toUpperCase(Locale.ROOT));
        return m.find() ? m.group(1) + "/" + m.group(2) : null;
    }

    // A data fica na mesma linha do rótulo ("DATA DE NASCIMENTO 21/05/1990") ou na linha de baixo.
    // Aqui o rótulo pode estar no meio da linha ("DATA DE NASCIMENTO" contém "NASC")
    private static String dataDoRotulo(List<String> linhas, String... rotulos) {
        for (String rotulo : rotulos) {
            int i = indiceDaLinhaQueContem(linhas, rotulo);
            if (i < 0) continue;
            String naLinha = primeiro(DATA, linhas.get(i));
            if (naLinha != null) return naLinha;
            if (i + 1 < linhas.size()) return primeiro(DATA, linhas.get(i + 1));
        }
        return null;
    }

    // ---------- auxiliares ----------

    private static CampoExtraido bruto(String valor) {
        return valor == null || valor.isBlank() ? CampoExtraido.vazio() : CampoExtraido.de(valor, CONFIANCA_FIXA);
    }

    // O valor de um rótulo: o resto da mesma linha ("NOME: MARIA") ou, se não tiver, a linha seguinte
    private static String valorDoRotulo(List<String> linhas, String rotulo) {
        int i = indiceDoRotulo(linhas, rotulo);
        if (i < 0) return null;
        String resto = linhas.get(i).substring(rotulo.length()).replaceFirst("^[\\s:.\\-]+", "");
        if (!resto.isBlank()) return resto;
        return i + 1 < linhas.size() ? linhas.get(i + 1) : null;
    }

    // A primeira linha que COMEÇA com o rótulo (sem acentos e em maiúsculas: "Filiação" vira "FILIACAO")
    private static int indiceDoRotulo(List<String> linhas, String rotulo) {
        for (int i = 0; i < linhas.size(); i++) {
            if (semAcento(linhas.get(i)).startsWith(rotulo)) return i;
        }
        return -1;
    }

    private static int indiceDaLinhaQueContem(List<String> linhas, String rotulo) {
        for (int i = 0; i < linhas.size(); i++) {
            if (semAcento(linhas.get(i)).contains(rotulo)) return i;
        }
        return -1;
    }

    private static boolean ehRotulo(String linha) {
        String texto = semAcento(linha);
        return texto.startsWith("DATA") || texto.startsWith("NATURALIDADE") || texto.startsWith("CPF")
                || texto.startsWith("DOC") || texto.startsWith("ASSINATURA");
    }

    // Tira os acentos sem mudar o tamanho da linha (ela já está em NFC)
    static String semAcento(String texto) {
        StringBuilder resultado = new StringBuilder(texto.length());
        for (char c : texto.toCharArray()) {
            String decomposto = Normalizer.normalize(String.valueOf(c), Normalizer.Form.NFD);
            resultado.append(decomposto.charAt(0));
        }
        return resultado.toString().toUpperCase(Locale.ROOT);
    }

    // "SAO PAULO - SP 21/05/1990" → "SAO PAULO - SP" (o Tesseract junta colunas vizinhas na mesma linha)
    private static String semDatas(String texto) {
        return texto == null ? null : DATA.matcher(texto).replaceAll("").trim();
    }

    private static String primeiro(Pattern padrao, String texto) {
        Matcher m = padrao.matcher(texto);
        return m.find() ? m.group() : null;
    }
}
