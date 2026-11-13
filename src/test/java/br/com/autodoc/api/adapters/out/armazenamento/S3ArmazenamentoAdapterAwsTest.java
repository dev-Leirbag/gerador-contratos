package br.com.autodoc.api.adapters.out.armazenamento;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Teste com o S3 DE VERDADE: só roda quando você pede, com TESTAR_AWS=true (e as variáveis da AWS e o S3_BUCKET).
 * No CI e no build normal ele é pulado, para não gastar créditos. Cada execução custa uma fração de centavo.
 *
 * Confere o que só dá para provar no S3 real: o link temporário baixa o arquivo, deixa de funcionar depois
 * da validade, e a URL sem a assinatura é negada (o bucket é privado).
 */
@EnabledIfEnvironmentVariable(named = "TESTAR_AWS", matches = "true")
class S3ArmazenamentoAdapterAwsTest {

    Region regiao = Region.of(System.getenv("AWS_REGION"));
    S3Client s3Client = S3Client.builder().region(regiao).build();
    S3Presigner s3Presigner = S3Presigner.builder().region(regiao).build();
    S3ArmazenamentoAdapter adapter = new S3ArmazenamentoAdapter(s3Client, s3Presigner, System.getenv("S3_BUCKET"));

    HttpClient http = HttpClient.newHttpClient();
    String chave = "testes/" + UUID.randomUUID() + ".pdf";
    byte[] conteudo = "um PDF de teste".getBytes();

    @AfterEach
    void apagarOArquivoDeTeste() {
        adapter.apagar(chave);
    }

    @Test
    void oLinkTemporarioBaixaOArquivo() throws Exception {
        adapter.salvar(chave, conteudo, "application/pdf");

        HttpResponse<byte[]> resposta = baixar(adapter.gerarLinkTemporario(chave, Duration.ofMinutes(1)));

        assertEquals(200, resposta.statusCode());
        assertArrayEquals(conteudo, resposta.body());
    }

    @Test
    void oLinkParaDeFuncionarDepoisDaValidade() throws Exception {
        adapter.salvar(chave, conteudo, "application/pdf");
        String link = adapter.gerarLinkTemporario(chave, Duration.ofSeconds(2));

        Thread.sleep(4_000);   // espera o link vencer

        assertEquals(403, baixar(link).statusCode());   // "Request has expired"
    }

    @Test
    void aUrlSemAssinaturaENegada() throws Exception {
        adapter.salvar(chave, conteudo, "application/pdf");
        String link = adapter.gerarLinkTemporario(chave, Duration.ofMinutes(1));
        String semAssinatura = link.substring(0, link.indexOf('?'));

        assertEquals(403, baixar(semAssinatura).statusCode());   // "Access Denied": o bucket é privado
    }

    @Test
    void leOArquivoSalvo() {
        adapter.salvar(chave, conteudo, "application/pdf");

        assertArrayEquals(conteudo, adapter.ler(chave));
    }

    private HttpResponse<byte[]> baixar(String url) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create(url)).GET().build(), HttpResponse.BodyHandlers.ofByteArray());
    }
}
