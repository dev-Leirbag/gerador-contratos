package br.com.autodoc.api.infra.config;

import org.springdoc.core.properties.SwaggerUiConfigParameters;
import org.springdoc.core.properties.SwaggerUiConfigProperties;
import org.springdoc.core.properties.SwaggerUiOAuthProperties;
import org.springdoc.core.providers.ObjectMapperProvider;
import org.springdoc.webmvc.ui.SwaggerIndexPageTransformer;
import org.springdoc.webmvc.ui.SwaggerWelcomeCommon;

import java.io.IOException;
import java.io.InputStream;

/**
 * Faz o Swagger autorizar o token sozinho: depois de um POST /auth/login com sucesso,
 * o token da resposta já vai em todas as abas, sem precisar colar no botão "Authorize".
 *
 * O springdoc monta o arquivo swagger-initializer.js (a configuração da página do Swagger).
 * Aqui acrescentamos um "responseInterceptor", uma função do Swagger UI que roda a cada resposta.
 */
public class SwaggerTokenAutomaticoTransformer extends SwaggerIndexPageTransformer {

    private static final String INTERCEPTADOR_DO_LOGIN = """
                responseInterceptor: function (resposta) {
                  var loginComSucesso = resposta.ok && resposta.url && resposta.url.indexOf('/auth/login') !== -1;
                  if (loginComSucesso && resposta.body && resposta.body.token) {
                    window.ui.preauthorizeApiKey('token', resposta.body.token);
                  }
                  return resposta;
                },
            """;

    public SwaggerTokenAutomaticoTransformer(SwaggerUiConfigProperties swaggerUiConfigProperties,
                                             SwaggerUiOAuthProperties swaggerUiOAuthProperties,
                                             SwaggerWelcomeCommon swaggerWelcomeCommon,
                                             ObjectMapperProvider objectMapperProvider) {
        super(swaggerUiConfigProperties, swaggerUiOAuthProperties, swaggerWelcomeCommon, objectMapperProvider);
    }

    @Override
    protected String defaultTransformations(SwaggerUiConfigParameters parametros, InputStream arquivo) throws IOException {
        String javascript = super.defaultTransformations(parametros, arquivo);
        return javascript.replace("SwaggerUIBundle({", "SwaggerUIBundle({\n" + INTERCEPTADOR_DO_LOGIN);
    }
}
