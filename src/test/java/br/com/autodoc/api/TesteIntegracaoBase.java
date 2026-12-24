package br.com.autodoc.api;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
// O CI não tem o .env. Por isso:
// - um segredo falso do JWT (sem ele, o Spring nem sobe);
// - nenhum armazenamento da AWS: os testes nunca chamam a AWS de verdade (cada chamada gasta créditos).
//   No lugar do S3 entra o ArmazenamentoFalso, em memória: o GeracaoContratoService precisa de um armazenamento
//   para o Spring subir. Fica aqui na base para todos os testes usarem o mesmo contexto (sobe uma vez só).
// - nenhum RabbitMQ: a FilaFalsa gera o PDF na hora. Só o FilaDeGeracaoFluxoTest sobe a fila de verdade.
@Import({ArmazenamentoFalso.class, FilaFalsa.class})
@TestPropertySource(properties = {
        "app.jwt.segredo=segredo-apenas-para-testes-com-mais-de-32-caracteres",
        "app.storage.provider=nenhum",
        "app.ocr.provider=nenhum",
        "app.fila.provider=nenhum"
})
public abstract class TesteIntegracaoBase {

    @ServiceConnection  // O spring pega a URL, o usuario e a senha do container sozinho
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    static {
        postgres.start();
    }
}
