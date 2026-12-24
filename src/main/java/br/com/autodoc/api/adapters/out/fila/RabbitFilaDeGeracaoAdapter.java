package br.com.autodoc.api.adapters.out.fila;

import br.com.autodoc.api.adapters.fila.MensagemDeGeracao;
import br.com.autodoc.api.application.ports.out.FilaDeGeracaoPort;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
@ConditionalOnProperty(name = "app.fila.provider", havingValue = "rabbitmq")
@RequiredArgsConstructor
public class RabbitFilaDeGeracaoAdapter implements FilaDeGeracaoPort {

    private static final int ESPERA_DA_CONFIRMACAO_EM_SEGUNDOS = 5;

    private final RabbitTemplate rabbitTemplate;

    @Override
    public void publicar(Long contratoId, Long tenantId) {
        // O convertAndSend não espera o RabbitMQ. Quem avisa que a mensagem foi guardada é o CorrelationData
        CorrelationData confirmacao = new CorrelationData();
        rabbitTemplate.convertAndSend("", MensagemDeGeracao.FILA, new MensagemDeGeracao(contratoId, tenantId), confirmacao);
        esperarConfirmacao(confirmacao);
    }

    private void esperarConfirmacao(CorrelationData confirmacao) {
        try {
            boolean aceita = confirmacao.getFuture().get(ESPERA_DA_CONFIRMACAO_EM_SEGUNDOS, TimeUnit.SECONDS).ack();
            // O RabbitMQ também "confirma" uma mensagem que não tinha fila para receber: ela volta no getReturned
            if (!aceita || confirmacao.getReturned() != null) {
                throw new IllegalStateException("O RabbitMQ não guardou a mensagem");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("A espera pela confirmação do RabbitMQ foi interrompida", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("O RabbitMQ não confirmou a mensagem", e);
        }
    }
}
