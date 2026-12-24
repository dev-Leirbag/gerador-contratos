package br.com.autodoc.api.infra.config;

import br.com.autodoc.api.adapters.fila.MensagemDeGeracao;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.ImmediateRequeueAmqpException;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.config.RetryInterceptorBuilder;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConversionException;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * As filas do RabbitMQ. O Spring cria as duas sozinho na primeira conexão, se ainda não existirem.
 */
@Configuration
@ConditionalOnProperty(name = "app.fila.provider", havingValue = "rabbitmq")
public class FilaConfig {

    // Quorum é a fila que guarda as mensagens em disco e conta as entregas. O limite protege de uma mensagem que
    // derruba a aplicação: ela voltaria para a fila sem parar, e na sexta entrega vai para a fila de falhas
    @Bean
    Queue filaDeGeracao() {
        return QueueBuilder.durable(MensagemDeGeracao.FILA)
                .quorum()
                .deliveryLimit(5)
                .deadLetterExchange("")
                .deadLetterRoutingKey(MensagemDeGeracao.FILA_DE_FALHAS)
                .build();
    }

    @Bean
    Queue filaDeFalhas() {
        return QueueBuilder.durable(MensagemDeGeracao.FILA_DE_FALHAS).build();
    }

    // As mensagens vão em JSON (o padrão do Spring é a serialização do Java)
    @Bean
    MessageConverter conversorDeMensagens() {
        return new JacksonJsonMessageConverter();
    }

    /**
     * O consumidor da fila de falhas não pode perder a mensagem, senão o contrato ficaria GERANDO para sempre.
     * Se ele mesmo falhar (o banco ainda fora do ar), espera cada vez mais e devolve a mensagem para a fila.
     */
    @Bean
    SimpleRabbitListenerContainerFactory fabricaDaFilaDeFalhas(ConnectionFactory connectionFactory, MessageConverter conversorDeMensagens,
                                                               @Value("${app.fila.falhas.intervalo-inicial-ms:2000}") long intervaloInicial) {
        SimpleRabbitListenerContainerFactory fabrica = new SimpleRabbitListenerContainerFactory();
        fabrica.setConnectionFactory(connectionFactory);
        fabrica.setMessageConverter(conversorDeMensagens);
        fabrica.setPrefetchCount(1);
        fabrica.setAdviceChain(RetryInterceptorBuilder.stateless()
                .maxRetries(4)
                .backOffOptions(intervaloInicial, 2, 30_000)
                .recoverer((mensagem, causa) -> {
                    // Uma mensagem que nem dá para ler nunca vai funcionar: descarta, para não travar as outras
                    if (causa.getCause() instanceof MessageConversionException) {
                        throw new AmqpRejectAndDontRequeueException("Mensagem ilegível na fila de falhas", causa);
                    }
                    throw new ImmediateRequeueAmqpException("Ainda não foi possível registrar a falha", causa);
                })
                .build());
        return fabrica;
    }
}
