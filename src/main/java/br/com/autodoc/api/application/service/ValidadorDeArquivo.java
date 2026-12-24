package br.com.autodoc.api.application.service;

import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;

import java.util.Arrays;

/**
 * Confere os arquivos enviados: o documento ANTES de chamar o OCR (um arquivo recusado aqui não gasta crédito
 * do Textract) e o PDF assinado antes de guardar.
 */
final class ValidadorDeArquivo {

    private static final int TAMANHO_MAXIMO = 5 * 1024 * 1024;   // 5 MB
    private static final int TAMANHO_MAXIMO_PDF_ASSINADO = 10 * 1024 * 1024;   // 10 MB

    private ValidadorDeArquivo() {
    }

    static void validar(byte[] arquivo) {
        if (arquivo == null || arquivo.length == 0) throw new RegraNegocioException("Envie um arquivo");
        if (arquivo.length > TAMANHO_MAXIMO) throw new RegraNegocioException("O arquivo pode ter no máximo 5 MB");

        // Confere o CONTEÚDO real, pelos primeiros bytes, e não pela extensão (que é fácil de falsificar).
        // O copyOf completa com zeros um arquivo com menos de 4 bytes, que então é recusado.
        byte[] inicio = Arrays.copyOf(arquivo, 4);
        boolean jpeg = inicio[0] == (byte) 0xFF && inicio[1] == (byte) 0xD8;
        boolean png = inicio[0] == (byte) 0x89 && inicio[1] == 'P' && inicio[2] == 'N' && inicio[3] == 'G';

        if (!jpeg && !png && !ehPdf(inicio)) throw new RegraNegocioException("Formato não suportado. Envie JPG, PNG ou PDF");
    }

    static void validarPdfAssinado(byte[] arquivo) {
        if (arquivo == null || arquivo.length == 0) throw new RegraNegocioException("Envie o PDF assinado");
        if (arquivo.length > TAMANHO_MAXIMO_PDF_ASSINADO) throw new RegraNegocioException("O PDF assinado pode ter no máximo 10 MB");
        if (!ehPdf(Arrays.copyOf(arquivo, 4))) throw new RegraNegocioException("O contrato assinado precisa ser um PDF");
    }

    private static boolean ehPdf(byte[] inicio) {
        return inicio[0] == '%' && inicio[1] == 'P' && inicio[2] == 'D' && inicio[3] == 'F';
    }
}
