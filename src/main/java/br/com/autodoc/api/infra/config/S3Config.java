package br.com.autodoc.api.infra.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

/**
 * Cria os clientes do S3. As credenciais vêm sozinhas das variáveis AWS_ACCESS_KEY_ID e AWS_SECRET_ACCESS_KEY.
 * Só existe com app.storage.provider=s3 (nos testes, nada da AWS é criado).
 */
@Configuration
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "s3")
public class S3Config {

    @Bean
    S3Client s3Client(@Value("${AWS_REGION}") String regiao) {
        return S3Client.builder().region(Region.of(regiao)).build();
    }

    // Gera os links temporários (pré-assinados) para o download
    @Bean
    S3Presigner s3Presigner(@Value("${AWS_REGION}") String regiao) {
        return S3Presigner.builder().region(Region.of(regiao)).build();
    }
}
