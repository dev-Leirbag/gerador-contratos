package br.com.autodoc.api.adapters.in.fila;

import br.com.autodoc.api.adapters.fila.MensagemDeGeracao;
import br.com.autodoc.api.adapters.in.service.GeracaoContratoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * A porta de entrada da fila, como o controller é a do HTTP: só recebe a mensagem e chama o service.
 * As tentativas e a fila de falhas estão no application.properties e na FilaConfig.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.fila.provider", havingValue = "rabbitmq")
@RequiredArgsConstructor
public class GeracaoContratoConsumidor {

    private final GeracaoContratoService geracaoContratoService;

    @RabbitListener(queues = MensagemDeGeracao.FILA)
    public void gerar(MensagemDeGeracao mensagem) {
        comTenantNoLog(mensagem, () -> geracaoContratoService.processar(mensagem.contratoId(), mensagem.tenantId()));
    }

    @RabbitListener(queues = MensagemDeGeracao.FILA_DE_FALHAS, containerFactory = "fabricaDaFilaDeFalhas")
    public void registrarFalha(MensagemDeGeracao mensagem) {
        comTenantNoLog(mensagem, () -> {
            log.error("A geração do contrato {} falhou em todas as tentativas", mensagem.contratoId());
            geracaoContratoService.registrarFalha(mensagem.contratoId(), mensagem.tenantId());
        });
    }

    // Mostra a empresa em cada linha de log, como o TenantNoLogFilter faz nas requisições
    private void comTenantNoLog(MensagemDeGeracao mensagem, Runnable trabalho) {
        try (MDC.MDCCloseable ignorado = MDC.putCloseable("tenantId", String.valueOf(mensagem.tenantId()))) {
            trabalho.run();
        }
    }
}
