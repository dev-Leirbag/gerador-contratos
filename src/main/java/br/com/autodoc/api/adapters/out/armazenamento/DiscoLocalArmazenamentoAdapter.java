package br.com.autodoc.api.adapters.out.armazenamento;

import br.com.autodoc.api.application.domain.exceptions.RecursoNaoEncontradoException;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.ArmazenamentoArquivoPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URLEncoder;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.Duration;

import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * Guarda os PDFs numa pasta da própria máquina (app.storage.provider=local): grátis, sem AWS.
 * A chave vira o caminho dentro da pasta: "tenants/3/contratos/42.pdf" → ./arquivos/tenants/3/contratos/42.pdf
 */
@Component
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local")
public class DiscoLocalArmazenamentoAdapter implements ArmazenamentoArquivoPort {

    private final Path pasta;

    public DiscoLocalArmazenamentoAdapter(@Value("${app.storage.local.pasta:./arquivos}") Path pasta) {
        this.pasta = pasta.toAbsolutePath().normalize();
    }

    @Override
    public void salvar(String chave, byte[] conteudo, String tipoConteudo) {
        Path arquivo = caminhoSeguro(chave);
        try {
            Files.createDirectories(arquivo.getParent());
            Files.write(arquivo, conteudo);
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao gravar " + chave, e);
        }
    }

    @Override
    public String gerarLinkTemporario(String chave, Duration validade) {
        // Não existe link assinado no disco: o download passa por um endpoint autenticado da própria API
        return "/arquivos?chave=" + URLEncoder.encode(chave, UTF_8);
    }

    @Override
    public byte[] ler(String chave) {
        try {
            return Files.readAllBytes(caminhoSeguro(chave));
        } catch (NoSuchFileException e) {
            throw new RecursoNaoEncontradoException("Arquivo não encontrado");
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao ler " + chave, e);
        }
    }

    @Override
    public void apagar(String chave) {
        try {
            Files.deleteIfExists(caminhoSeguro(chave));
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao apagar " + chave, e);
        }
    }

    // Impede o truque "../../" (e um caminho absoluto) para ler ou gravar fora da pasta
    private Path caminhoSeguro(String chave) {
        Path arquivo = pasta.resolve(chave).normalize();
        if (!arquivo.startsWith(pasta) || arquivo.equals(pasta)) {
            throw new RegraNegocioException("Chave inválida");
        }
        return arquivo;
    }
}
