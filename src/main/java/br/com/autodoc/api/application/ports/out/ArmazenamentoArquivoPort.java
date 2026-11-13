package br.com.autodoc.api.application.ports.out;

import java.time.Duration;

/**
 * Onde os arquivos (os PDFs dos contratos) ficam guardados. Genérica: serve para o S3 e, depois, para o disco local.
 */
public interface ArmazenamentoArquivoPort {

    void salvar(String chave, byte[] conteudo, String tipoConteudo);

    // Um link que baixa o arquivo e para de funcionar depois da validade
    String gerarLinkTemporario(String chave, Duration validade);

    void apagar(String chave);

    // Usada só pelo armazenamento em disco local (no S3, o download é pelo link temporário)
    byte[] ler(String chave);
}
