package br.com.autodoc.api.infra.config;

import br.com.autodoc.api.adapters.in.controller.AuthController;
import br.com.autodoc.api.adapters.in.controller.TenantController;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.parameters.HeaderParameter;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Set;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI documentacao() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Gerador de Contratos")
                        .version("v1")
                        .description("Extração de dados de documentos e geração de contratos em PDF"))
                // Cria o botão "Authorize", onde você cola o token do login
                .components(new Components().addSecuritySchemes("token",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("token"));
    }

    /**
     * TEMPORÁRIO: mostra o campo X-Tenant-Id em cada endpoint que precisa dele, para dar para testar pelo Swagger.
     * Sai junto com o TenantPorHeaderAdapter, na task de multi-tenant (o tenant passa a vir do token).
     */
    @Bean
    OperationCustomizer headerDoTenant() {
        Set<Class<?>> semTenant = Set.of(AuthController.class, TenantController.class);
        return (operacao, metodo) -> {
            if (!semTenant.contains(metodo.getBeanType())) {
                operacao.addParametersItem(new HeaderParameter()
                        .name("X-Tenant-Id")
                        .required(true)
                        .description("Id da empresa (temporário: depois virá do token)")
                        .schema(new IntegerSchema()));
            }
            return operacao;
        };
    }
}
