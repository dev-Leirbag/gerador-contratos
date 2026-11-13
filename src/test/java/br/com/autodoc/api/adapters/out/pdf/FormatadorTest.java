package br.com.autodoc.api.adapters.out.pdf;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FormatadorTest {

    @Test
    void formataOCpf() {
        assertEquals("123.456.789-09", Formatador.cpf("12345678909"));
    }

    @Test
    void formataOCnpj() {
        assertEquals("11.222.333/0001-81", Formatador.cnpj("11222333000181"));
    }

    @Test
    void escreveADataPorExtensoEmPortugues() {
        assertEquals("29 de setembro de 2026", Formatador.dataPorExtenso(LocalDate.of(2026, 9, 29)));
        assertEquals("1 de março de 2027", Formatador.dataPorExtenso(LocalDate.of(2027, 3, 1)));
    }
}
