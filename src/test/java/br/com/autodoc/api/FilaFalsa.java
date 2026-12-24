package br.com.autodoc.api;

import br.com.autodoc.api.adapters.in.service.GeracaoContratoService;
import br.com.autodoc.api.application.ports.out.FilaDeGeracaoPort;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

/**
 * Uma fila sem RabbitMQ: publicar já processa, na mesma hora e na mesma transação do teste.
 * A TesteIntegracaoBase registra esta classe como o bean da port. O teste da fila de verdade é o FilaDeGeracaoFluxoTest.
 */
@ConditionalOnProperty(name = "app.fila.provider", havingValue = "nenhum")
@RequiredArgsConstructor
public class FilaFalsa implements FilaDeGeracaoPort {

    // O service precisa da fila, e a fila falsa precisa do service. O ObjectProvider só busca o service na hora de usar
    private final ObjectProvider<GeracaoContratoService> geracaoContratoService;

    @Override
    public void publicar(Long contratoId, Long tenantId) {
        geracaoContratoService.getObject().processar(contratoId, tenantId);
    }
}
