package br.com.autodoc.api.adapters.out.armazenamento;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.net.URI;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Os dois clientes da AWS são mocks: nenhuma chamada de verdade, nenhum crédito gasto.
 */
class S3ArmazenamentoAdapterTest {

    S3Client s3Client = mock(S3Client.class);
    S3Presigner s3Presigner = mock(S3Presigner.class);
    S3ArmazenamentoAdapter adapter = new S3ArmazenamentoAdapter(s3Client, s3Presigner, "bucket-de-teste");

    @Test
    void salvaNoBucketENaChaveCertos() {
        adapter.salvar("tenants/3/contratos/42.pdf", "conteudo".getBytes(), "application/pdf");

        // o "captor" captura o pedido que o adapter enviou ao S3, para a gente conferir
        ArgumentCaptor<PutObjectRequest> pedido = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(pedido.capture(), any(RequestBody.class));
        assertEquals("bucket-de-teste", pedido.getValue().bucket());
        assertEquals("tenants/3/contratos/42.pdf", pedido.getValue().key());
        assertEquals("application/pdf", pedido.getValue().contentType());
    }

    @Test
    void geraOLinkTemporarioComAValidadePedida() throws Exception {
        PresignedGetObjectRequest assinado = mock(PresignedGetObjectRequest.class);
        when(assinado.url()).thenReturn(URI.create("https://bucket-de-teste.s3.amazonaws.com/tenants/3/contratos/42.pdf?X-Amz-Signature=abc").toURL());
        when(s3Presigner.presignGetObject(any(GetObjectPresignRequest.class))).thenReturn(assinado);

        String link = adapter.gerarLinkTemporario("tenants/3/contratos/42.pdf", Duration.ofMinutes(10));

        assertEquals("https://bucket-de-teste.s3.amazonaws.com/tenants/3/contratos/42.pdf?X-Amz-Signature=abc", link);
        ArgumentCaptor<GetObjectPresignRequest> pedido = ArgumentCaptor.forClass(GetObjectPresignRequest.class);
        verify(s3Presigner).presignGetObject(pedido.capture());
        assertEquals(Duration.ofMinutes(10), pedido.getValue().signatureDuration());
        assertEquals("bucket-de-teste", pedido.getValue().getObjectRequest().bucket());
        assertEquals("tenants/3/contratos/42.pdf", pedido.getValue().getObjectRequest().key());
    }

    @Test
    void apagaNoBucketENaChaveCertos() {
        adapter.apagar("tenants/3/contratos/42.pdf");

        ArgumentCaptor<DeleteObjectRequest> pedido = ArgumentCaptor.forClass(DeleteObjectRequest.class);
        verify(s3Client).deleteObject(pedido.capture());
        assertEquals("bucket-de-teste", pedido.getValue().bucket());
        assertEquals("tenants/3/contratos/42.pdf", pedido.getValue().key());
    }

    @Test
    void leOConteudoDoArquivo() {
        ResponseBytes<GetObjectResponse> resposta =
                ResponseBytes.fromByteArray(GetObjectResponse.builder().build(), "conteudo".getBytes());
        when(s3Client.getObjectAsBytes(any(GetObjectRequest.class))).thenReturn(resposta);

        assertArrayEquals("conteudo".getBytes(), adapter.ler("tenants/3/contratos/42.pdf"));
    }
}
