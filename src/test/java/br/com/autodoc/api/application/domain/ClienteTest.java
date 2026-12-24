package br.com.autodoc.api.application.domain;

import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class ClienteTest {

    Clock hoje = Clock.fixed(Instant.parse("2026-09-29T12:00:00Z"), ZoneOffset.UTC);

    private Cliente cliente;

    @BeforeEach
    void setUp() {
        cliente = new Cliente();
    }

    @Test
    void quemFaz18AnosHojeEhMaiorDeIdade(){
        cliente.setDataNascimento(LocalDate.of(2008, 9, 29));

        boolean EhMaiorDeIdade = cliente.isMaiorDeIdade(hoje);

        assertTrue(EhMaiorDeIdade);
    }

    @Test
    void quemFaz18AnosAmanhaNaoEhMaiorDeIdade(){
        cliente.setDataNascimento(LocalDate.of(2008, 9, 30));

        boolean EhMaiorDeIdade = cliente.isMaiorDeIdade(hoje);

        assertFalse(EhMaiorDeIdade);
    }

    @Test
    void documentoQueVenceHojeAindaEhValido(){
        cliente.setDataValidade(LocalDate.of(2026, 9, 29));

        boolean documentoValido = cliente.isDocumentoValido(hoje);

        assertTrue(documentoValido);
    }

    @Test
    void documentoQueVenceuOntemEhInvalido(){
        cliente.setDataValidade(LocalDate.of(2026, 9, 28));

        boolean documentoValido = cliente.isDocumentoValido(hoje);

        assertFalse(documentoValido);
    }

    @Test
    void documentoSemValidadeEhValido(){
        cliente.setDataValidade(null);      // o RG não tem data de validade

        boolean documentoValido = cliente.isDocumentoValido(hoje);

        assertTrue(documentoValido);
    }

    @Test
    void cpfEhGuardadoSoComNumero(){
        cliente.setCpf("123.456.789-09");

        assertEquals("12345678909", cliente.getCpf());
    }

    @Test
    void menorDeIdadeNaoPodeTerContrato(){
        cliente.setDataNascimento(LocalDate.of(2008, 9, 30));

       RegraNegocioException exception = assertThrows(
               RegraNegocioException.class, () -> cliente.validarParaContrato(hoje)
       );

       assertEquals("O cliente precisa ser maior de idade", exception.getMessage());
    }

    @Test
    void documentoNaoEhValido(){
        cliente.setDataValidade(LocalDate.of(2026, 9, 28));
        cliente.setDataNascimento(LocalDate.of(2008, 9, 29));

        RegraNegocioException exception = assertThrows(
                RegraNegocioException.class, () -> cliente.validarParaContrato(hoje)
        );

        assertEquals("O documento do cliente está vencido", exception.getMessage());
    }

    @Test
    void semConferirONomeDaMaeNaoTemContrato(){
        cliente.setDataNascimento(LocalDate.of(1990, 5, 21));
        cliente.setNomeMaeConferido(false);

        RegraNegocioException exception = assertThrows(
                RegraNegocioException.class, () -> cliente.validarParaContrato(hoje)
        );
        assertEquals("Confira o nome da mãe do cliente antes de gerar o contrato", exception.getMessage());

        cliente.conferirNomeMae("Ana da Silva");

        assertEquals("Ana da Silva", cliente.getNomeMae());
        assertDoesNotThrow(() -> cliente.validarParaContrato(hoje));
    }
}
