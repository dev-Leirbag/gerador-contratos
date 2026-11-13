package br.com.autodoc.api.adapters.out.armazenamento;

import br.com.autodoc.api.application.domain.exceptions.RecursoNaoEncontradoException;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class DiscoLocalArmazenamentoAdapterTest {

    @TempDir
    Path pasta;                          // o JUnit cria uma pasta temporária e apaga no fim
    DiscoLocalArmazenamentoAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new DiscoLocalArmazenamentoAdapter(pasta);
    }

    @Test
    void salvaELeOArquivo() {
        adapter.salvar("tenants/1/contratos/9.pdf", "abc".getBytes(), "application/pdf");

        assertArrayEquals("abc".getBytes(), adapter.ler("tenants/1/contratos/9.pdf"));
        assertTrue(Files.exists(pasta.resolve("tenants/1/contratos/9.pdf")));   // criou as pastas no caminho
    }

    @Test
    void apagaOArquivo() {
        adapter.salvar("tenants/1/contratos/9.pdf", "abc".getBytes(), "application/pdf");

        adapter.apagar("tenants/1/contratos/9.pdf");

        assertFalse(Files.exists(pasta.resolve("tenants/1/contratos/9.pdf")));
    }

    @Test
    void arquivoQueNaoExisteDa404() {
        assertThrows(RecursoNaoEncontradoException.class, () -> adapter.ler("tenants/1/contratos/nao-existe.pdf"));
    }

    @Test
    void chaveComPontosEhRecusada() {
        assertThrows(RegraNegocioException.class,
                () -> adapter.salvar("../fora.pdf", new byte[0], "application/pdf"));
        assertThrows(RegraNegocioException.class,
                () -> adapter.ler("tenants/1/../../../segredo.txt"));
    }

    @Test
    void caminhoAbsolutoEhRecusado() {
        String foraDaPasta = pasta.getParent().resolve("fora.pdf").toAbsolutePath().toString();

        assertThrows(RegraNegocioException.class, () -> adapter.ler(foraDaPasta));
    }

    @Test
    void oLinkApontaParaOEndpointDaApi() {
        String link = adapter.gerarLinkTemporario("tenants/1/contratos/9.pdf", Duration.ofMinutes(10));

        assertEquals("/arquivos?chave=tenants%2F1%2Fcontratos%2F9.pdf", link);
    }
}
