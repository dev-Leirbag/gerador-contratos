package br.com.autodoc.api.application.service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * A "impressão digital" de um arquivo: se um único byte mudar, o resultado é outro.
 */
final class Hash {

    private Hash() {
    }

    static String sha256(byte[] conteudo) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(conteudo));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("O Java sempre tem SHA-256", e);
        }
    }
}
