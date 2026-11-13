package br.com.autodoc.api.infra.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.textract.TextractClient;

/**
 * Cria o cliente do Textract (o mesmo desenho do S3Config). As credenciais vêm de AWS_ACCESS_KEY_ID e
 * AWS_SECRET_ACCESS_KEY. Só existe com app.ocr.provider=aws (nos testes, nada da AWS é criado).
 */
@Configuration
@ConditionalOnProperty(name = "app.ocr.provider", havingValue = "aws")
public class TextractConfig {

    @Bean
    TextractClient textractClient(@Value("${AWS_REGION}") String regiao) {
        return TextractClient.builder().region(Region.of(regiao)).build();
    }
}
