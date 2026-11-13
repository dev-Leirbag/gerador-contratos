package br.com.autodoc.api.infra.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.properties.SwaggerUiConfigProperties;
import org.springdoc.core.properties.SwaggerUiOAuthProperties;
import org.springdoc.core.providers.ObjectMapperProvider;
import org.springdoc.webmvc.ui.SwaggerIndexTransformer;
import org.springdoc.webmvc.ui.SwaggerWelcomeCommon;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI documentacao() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Gerador de Contratos")
                        .version("v1")
                        .description("Extração de dados de documentos e geração de contratos em PDF"))
                // As abas, nesta ordem: o nome de cada uma é o @Tag do controller
                .tags(List.of(
                        new Tag().name("Login").description("Gera o token de acesso"),
                        new Tag().name("Empresa").description("Cadastro de empresas (tenants)"),
                        new Tag().name("Usuário").description("Cadastro de usuários da empresa"),
                        new Tag().name("Cliente").description("Cadastro de clientes da empresa"),
                        new Tag().name("Contrato").description("Contratos dos clientes"),
                        new Tag().name("Documento").description("Leitura dos dados do RG ou da CNH (OCR)"),
                        new Tag().name("Arquivo").description("Download dos PDFs guardados no disco local")))
                // Cria o botão "Authorize", onde você cola o token do login
                .components(new Components().addSecuritySchemes("token",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("token"));
    }

    /**
     * Depois do login, o token é carregado sozinho em todas as abas (ver SwaggerTokenAutomaticoTransformer).
     * Só existe quando o Swagger está ligado: desligado, o springdoc nem cria as peças que ele usa.
     */
    @Bean
    @ConditionalOnProperty(name = "springdoc.swagger-ui.enabled", havingValue = "true", matchIfMissing = true)
    SwaggerIndexTransformer swaggerTokenAutomatico(SwaggerUiConfigProperties swaggerUiConfigProperties,
                                                   SwaggerUiOAuthProperties swaggerUiOAuthProperties,
                                                   SwaggerWelcomeCommon swaggerWelcomeCommon,
                                                   ObjectMapperProvider objectMapperProvider) {
        return new SwaggerTokenAutomaticoTransformer(swaggerUiConfigProperties, swaggerUiOAuthProperties,
                swaggerWelcomeCommon, objectMapperProvider);
    }
}
