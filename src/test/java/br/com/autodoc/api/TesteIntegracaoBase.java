package br.com.autodoc.api;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
// O CI não tem o .env. Por isso:
// - um segredo falso do JWT (sem ele, o Spring nem sobe);
// - nenhum armazenamento da AWS: os testes nunca chamam a AWS de verdade (cada chamada gasta créditos).
@TestPropertySource(properties = {
        "app.jwt.segredo=segredo-apenas-para-testes-com-mais-de-32-caracteres",
        "app.storage.provider=nenhum",
        "app.ocr.provider=nenhum"
})
public abstract class TesteIntegracaoBase {

    @ServiceConnection  // O spring pega a URL, o usuario e a senha do container sozinho
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    static {
        postgres.start();
    }
}
