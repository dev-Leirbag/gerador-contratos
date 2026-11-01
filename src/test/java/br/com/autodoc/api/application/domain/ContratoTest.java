package br.com.autodoc.api.application.domain;

import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
        contrato.concluirGeracao("teste");
        contrato.marcarComoAssinado();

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

        RegraNegocioException exception = assertThrows(RegraNegocioException.class, () -> contrato.marcarComoAssinado());

        assertEquals("Não foi possivel fazer essa operação com um contrato " + contrato.getStatus(), exception.getMessage());
    }

    @Test
    void naoPodeCancelarUmContratoAssinado(){

        contrato.iniciarGeracao();
        contrato.concluirGeracao("teste");
        contrato.marcarComoAssinado();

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
        contrato.concluirGeracao("teste");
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

}