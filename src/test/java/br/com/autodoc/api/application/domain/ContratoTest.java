package br.com.autodoc.api.application.domain;

import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ContratoTest {

    private Contrato contrato;

    @BeforeEach
    void setUp() {
        contrato = Contrato.novo("tipo", 1L, 1L);
    }

    @Test
    void contratoNovoNasceComoPendente(){
        assertEquals(StatusContrato.PENDENTE, contrato.getStatus());
    }

    @Test
    void fluxoFelizPendenteGerandoGeradoAssinado(){

        contrato.iniciarGeracao();
        contrato.concluirGeracao("teste", "hash-original");
        assinar();

        assertEquals(StatusContrato.ASSINADO, contrato.getStatus());
    }

    @Test
    void aposUmErroPodeTentarGerarNovamente(){

        contrato.iniciarGeracao();
        contrato.registrarErro("erro");
        contrato.iniciarGeracao();

        assertEquals(StatusContrato.GERANDO, contrato.getStatus());
    }

    @Test
    void naoPodeAssinarContratoPendente(){

        RegraNegocioException exception = assertThrows(RegraNegocioException.class, () -> assinar());

        assertEquals("Não foi possivel fazer essa operação com um contrato " + contrato.getStatus(), exception.getMessage());
    }

    @Test
    void naoPodeCancelarUmContratoAssinado(){

        contrato.iniciarGeracao();
        contrato.concluirGeracao("teste", "hash-original");
        assinar();

        RegraNegocioException exception = assertThrows(RegraNegocioException.class, () -> contrato.cancelar());

        assertEquals("Não foi possivel fazer essa operação com um contrato " + contrato.getStatus(), exception.getMessage());
    }

    @Test
    void podeCancelarUmContratoPendente(){

        contrato.cancelar();

        assertEquals(StatusContrato.CANCELADO, contrato.getStatus());
    }

    @Test
    void podeCancelarUmContratoGerado(){

        contrato.iniciarGeracao();
        contrato.concluirGeracao("teste", "hash-original");
        contrato.cancelar();

        assertEquals(StatusContrato.CANCELADO, contrato.getStatus());
    }

    @Test
    void podeCancelarUmContratoComErro(){

        contrato.iniciarGeracao();
        contrato.registrarErro("erro");
        contrato.cancelar();

        assertEquals(StatusContrato.CANCELADO, contrato.getStatus());
    }

    @Test
    void assinarGuardaQuemQuandoEAsImpressoesDigitais(){

        contrato.iniciarGeracao();
        contrato.concluirGeracao("original.pdf", "hash-original");
        contrato.marcarComoAssinado("assinado.pdf", "hash-assinado", 5L, LocalDateTime.of(2026, 9, 29, 14, 30));

        assertEquals("original.pdf", contrato.getChavePdf());           // o original continua guardado
        assertEquals("hash-original", contrato.getHashPdfOriginal());
        assertEquals("assinado.pdf", contrato.getChavePdfAssinado());
        assertEquals("hash-assinado", contrato.getHashPdfAssinado());
        assertEquals(5L, contrato.getAssinadoPor());
        assertEquals(LocalDateTime.of(2026, 9, 29, 14, 30), contrato.getAssinadoEm());
    }

    @Test
    void naoPodeAssinarSemOPdfAssinado(){

        contrato.iniciarGeracao();
        contrato.concluirGeracao("original.pdf", "hash-original");

        RegraNegocioException exception = assertThrows(RegraNegocioException.class,
                () -> contrato.marcarComoAssinado(null, null, 5L, LocalDateTime.now()));

        assertEquals("Envie o PDF assinado", exception.getMessage());
        assertEquals(StatusContrato.GERADO, contrato.getStatus());
        assertNull(contrato.getAssinadoEm());
    }

    // ---------- helper ----------

    private void assinar() {
        contrato.marcarComoAssinado("assinado.pdf", "hash-assinado", 5L, LocalDateTime.of(2026, 9, 29, 14, 30));
    }
}
