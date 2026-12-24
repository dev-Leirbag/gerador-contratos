package br.com.autodoc.api.application.ports.out;

/**
 * A fila dos contratos que esperam o PDF. O núcleo não sabe qual é a tecnologia (hoje, o RabbitMQ).
 */
public interface FilaDeGeracaoPort {

    /** Só volta sem exceção quando a fila confirmou que guardou a mensagem. */
    void publicar(Long contratoId, Long tenantId);
}
