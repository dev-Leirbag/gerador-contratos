package br.com.autodoc.api.adapters.out.fila;

import br.com.autodoc.api.adapters.fila.MensagemDeGeracao;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

class RabbitFilaDeGeracaoAdapterTest {

    RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
    RabbitFilaDeGeracaoAdapter adapter = new RabbitFilaDeGeracaoAdapter(rabbitTemplate);

    @Test
    void mensagemConfirmadaVoltaSemErro() {
        oRabbitResponde(confirmacao -> confirmacao.getFuture().complete(new CorrelationData.Confirm(true, null)));

        assertDoesNotThrow(() -> adapter.publicar(42L, 3L));
    }

    @Test
    void mensagemRecusadaEErro() {
        oRabbitResponde(confirmacao -> confirmacao.getFuture().complete(new CorrelationData.Confirm(false, "sem espaço")));

        assertThrows(IllegalStateException.class, () -> adapter.publicar(42L, 3L));
    }

    @Test
    void mensagemSemFilaParaReceberEErroMesmoConfirmada() {
        oRabbitResponde(confirmacao -> {
            confirmacao.setReturned(new ReturnedMessage(
                    new Message(new byte[0], new MessageProperties()), 312, "NO_ROUTE", "", MensagemDeGeracao.FILA));
            confirmacao.getFuture().complete(new CorrelationData.Confirm(true, null));
        });

        assertThrows(IllegalStateException.class, () -> adapter.publicar(42L, 3L));
    }

    @Test
    void rabbitForaDoArEErro() {
        doThrow(new AmqpConnectException(new java.net.ConnectException("recusada"))).when(rabbitTemplate)
                .convertAndSend(eq(""), eq(MensagemDeGeracao.FILA), any(Object.class), any(CorrelationData.class));

        assertThrows(AmqpConnectException.class, () -> adapter.publicar(42L, 3L));
    }

    // simula a resposta que o RabbitMQ daria para a mensagem publicada
    private void oRabbitResponde(Consumer<CorrelationData> resposta) {
        doAnswer(chamada -> {
            resposta.accept(chamada.getArgument(3));
            return null;
        }).when(rabbitTemplate).convertAndSend(eq(""), eq(MensagemDeGeracao.FILA),
                eq((Object) new MensagemDeGeracao(42L, 3L)), any(CorrelationData.class));
    }
}
