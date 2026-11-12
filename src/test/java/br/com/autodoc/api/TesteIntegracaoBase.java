package br.com.autodoc.api;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
// Segredo falso, só para os testes: o CI não tem o .env e, sem ele, o Spring nem sobe
@TestPropertySource(properties = "app.jwt.segredo=segredo-apenas-para-testes-com-mais-de-32-caracteres")
public abstract class TesteIntegracaoBase {

    @ServiceConnection  // O spring pega a URL, o usuario e a senha do container sozinho
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    static {
        postgres.start();
    }
}
