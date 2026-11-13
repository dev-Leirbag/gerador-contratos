package br.com.autodoc.api.application.service;

import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Limite de leituras de documento por empresa e por dia, para ninguém torrar os créditos do Textract.
 * Fica em memória: zera quando a aplicação reinicia, o que é suficiente para um projeto pessoal.
 */
public final class LimiteDeExtracoes {

    static final int MAXIMO_DE_LEITURAS_POR_DIA = 50;   // 50 lados = 25 RGs (frente e verso)

    private final Map<String, AtomicInteger> contador = new ConcurrentHashMap<>();
    private final Clock clock;

    public LimiteDeExtracoes(Clock clock) {
        this.clock = clock;
    }

    void registrarUso(Long tenantId, int leituras) {
        String hoje = LocalDate.now(clock).toString();
        contador.keySet().removeIf(chave -> !chave.endsWith(":" + hoje));   // descarta as contagens dos dias anteriores

        String chave = tenantId + ":" + hoje;                                 // zera sozinho a cada dia
        int usadas = contador.computeIfAbsent(chave, k -> new AtomicInteger()).addAndGet(leituras);
        if (usadas > MAXIMO_DE_LEITURAS_POR_DIA) {
            throw new RegraNegocioException("Limite diário de leituras de documentos atingido");
        }
    }
}
