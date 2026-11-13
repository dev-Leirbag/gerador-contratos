package br.com.autodoc.api.adapters.out.ocr;

/**
 * Confere os dois dígitos verificadores do CPF. Se o OCR ler um número errado, o cálculo quase sempre acusa.
 */
final class ValidadorDeCpf {

    private ValidadorDeCpf() {}

    static boolean valido(String cpf) {
        if (cpf == null || !cpf.matches("\\d{11}") || cpf.chars().distinct().count() == 1) {
            return false;   // precisa ter 11 números, e "111.111.111-11" e afins não valem
        }
        return digito(cpf, 9) == cpf.charAt(9) - '0' && digito(cpf, 10) == cpf.charAt(10) - '0';
    }

    // Calcula o dígito verificador da posição informada (9 = primeiro, 10 = segundo)
    private static int digito(String cpf, int posicao) {
        int soma = 0;
        for (int i = 0; i < posicao; i++) {
            soma += (cpf.charAt(i) - '0') * (posicao + 1 - i);
        }
        int resto = (soma * 10) % 11;
        return resto == 10 ? 0 : resto;
    }
}
