package br.com.autodoc.api;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@Testcontainers
public abstract class TesteIntegracaoBase {

    @Container
    @ServiceConnection  // O spring pega a URL, o usuario e a senha do container sozinho
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");
}
