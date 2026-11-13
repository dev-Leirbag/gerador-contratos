package br.com.autodoc.api.application.service;

import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class LimiteDeExtracoesTest {

    MutableClock relogio = new MutableClock(Instant.parse("2026-09-29T12:00:00Z"));
    LimiteDeExtracoes limite = new LimiteDeExtracoes(relogio);

    @Test
    void aLeitura51DoDiaERecusada() {
        for (int i = 0; i < 50; i++) {
            limite.registrarUso(1L, 1);
        }

        RegraNegocioException exception = assertThrows(RegraNegocioException.class, () -> limite.registrarUso(1L, 1));

        assertEquals("Limite diário de leituras de documentos atingido", exception.getMessage());
    }

    @Test
    void frenteEVersoContamDuasLeituras() {
        for (int i = 0; i < 25; i++) {
            limite.registrarUso(1L, 2);   // 25 RGs = 50 leituras
        }

        assertThrows(RegraNegocioException.class, () -> limite.registrarUso(1L, 1));
    }

    @Test
    void cadaEmpresaTemOSeuLimite() {
        for (int i = 0; i < 50; i++) {
            limite.registrarUso(1L, 1);
        }

        assertDoesNotThrow(() -> limite.registrarUso(2L, 1));
    }

    @Test
    void noDiaSeguinteOLimiteZera() {
        for (int i = 0; i < 50; i++) {
            limite.registrarUso(1L, 1);
        }

        relogio.agora = Instant.parse("2026-09-30T12:00:00Z");

        assertDoesNotThrow(() -> limite.registrarUso(1L, 1));
    }

    // Um relógio que o teste pode adiantar (o Clock.fixed não muda)
    static class MutableClock extends Clock {

        Instant agora;

        MutableClock(Instant agora) {
            this.agora = agora;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return agora;
        }
    }
}
