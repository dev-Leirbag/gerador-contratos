package br.com.autodoc.api.adapters.out.armazenamento;

import br.com.autodoc.api.application.ports.out.ArmazenamentoArquivoPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.time.Duration;

/**
 * Guarda os PDFs num bucket PRIVADO do S3. O download é sempre por um link temporário (pré-assinado),
 * porque o contrato tem CPF, RG e nome da mãe: uma URL fixa e pública valeria para sempre.
 *
 * Os pedidos ao S3 são montados "por extenso" (PutObjectRequest.builder()...), e não com a versão de atalho
 * (p -> ...): num mock, o atalho não chama o método principal, e o teste não conseguiria conferir o pedido.
 */
@Component
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "s3")
public class S3ArmazenamentoAdapter implements ArmazenamentoArquivoPort {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final String bucket;

    public S3ArmazenamentoAdapter(S3Client s3Client, S3Presigner s3Presigner,
                                  @Value("${app.storage.s3.bucket}") String bucket) {
        this.s3Client = s3Client;
        this.s3Presigner = s3Presigner;
        this.bucket = bucket;
    }

    @Override
    public void salvar(String chave, byte[] conteudo, String tipoConteudo) {
        PutObjectRequest pedido = PutObjectRequest.builder()
                .bucket(bucket)
                .key(chave)
                .contentType(tipoConteudo)
                .build();
        s3Client.putObject(pedido, RequestBody.fromBytes(conteudo));
    }

    @Override
    public String gerarLinkTemporario(String chave, Duration validade) {
        GetObjectPresignRequest pedido = GetObjectPresignRequest.builder()
                .signatureDuration(validade)
                .getObjectRequest(GetObjectRequest.builder().bucket(bucket).key(chave).build())
                .build();
        return s3Presigner.presignGetObject(pedido).url().toString();
    }

    @Override
    public void apagar(String chave) {
        s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(chave).build());
    }

    @Override
    public byte[] ler(String chave) {
        return s3Client.getObjectAsBytes(GetObjectRequest.builder().bucket(bucket).key(chave).build()).asByteArray();
    }
}
