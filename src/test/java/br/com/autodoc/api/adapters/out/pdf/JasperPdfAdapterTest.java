package br.com.autodoc.api.adapters.out.pdf;

import br.com.autodoc.api.application.domain.Cliente;
import br.com.autodoc.api.application.domain.Contrato;
import br.com.autodoc.api.application.domain.Tenant;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class JasperPdfAdapterTest {

    // Teste de unidade puro (sem Spring): o adapter é criado na mão, com a data congelada
    Clock hoje = Clock.fixed(Instant.parse("2026-09-29T12:00:00Z"), ZoneOffset.UTC);
    JasperPdfAdapter adapter = new JasperPdfAdapter(hoje);

    @Test
    void oPdfTemOsDadosDoClienteEDaEmpresaFormatados() throws IOException {
        byte[] pdf = adapter.gerar(contratoPrestacaoServico(), clienteMaria(), empresaTeste());

        String texto = extrairTexto(pdf);
        assertTrue(texto.contains("CONTRATO DE PRESTAÇÃO DE SERVIÇOS"));
        assertTrue(texto.contains("MARIA DA SILVA"));
        assertTrue(texto.contains("123.456.789-09"));        // CPF formatado
        assertTrue(texto.contains("1234567 (SSP)"));
        assertTrue(texto.contains("São Paulo"));
        assertTrue(texto.contains("Empresa Teste"));
        assertTrue(texto.contains("11.222.333/0001-81"));    // CNPJ formatado
        assertTrue(texto.contains("29 de setembro de 2026")); // data por extenso
    }

    @Test
    void oArquivoGeradoEUmPdfDeUmaPagina() throws IOException {
        byte[] pdf = adapter.gerar(contratoPrestacaoServico(), clienteMaria(), empresaTeste());

        try (PDDocument documento = Loader.loadPDF(pdf)) {   // se não fosse um PDF válido, o loadPDF falharia
            assertEquals(1, documento.getNumberOfPages());
        }
    }

    @Test
    void sabeQuaisTiposTemModelo() {
        assertTrue(adapter.temModelo("PRESTACAO_SERVICO"));   // existe o prestacao_servico.jrxml
        assertFalse(adapter.temModelo("TIPO_SEM_MODELO"));
        assertFalse(adapter.temModelo(null));
    }

    @Test
    void todoTipoDisponivelTemModelo() {
        List<String> tipos = adapter.tiposDisponiveis();

        assertTrue(tipos.contains("PRESTACAO_SERVICO"));
        // o que a lista oferece tem que ser aceito na criação do contrato
        tipos.forEach(tipo -> assertTrue(adapter.temModelo(tipo), "sem modelo: " + tipo));
    }

    @Test
    void tipoSemModeloLancaRegraNegocio() {
        Contrato semModelo = Contrato.novo("TIPO_QUE_NAO_EXISTE", 1L, 1L);

        RegraNegocioException exception = assertThrows(RegraNegocioException.class,
                () -> adapter.gerar(semModelo, clienteMaria(), empresaTeste()));

        assertEquals("Não existe modelo para o tipo de contrato TIPO_QUE_NAO_EXISTE", exception.getMessage());
    }

    @Test
    void cadaModeloECompiladoUmaVezSo() {
        JasperPdfAdapter adapterObservado = spy(new JasperPdfAdapter(hoje));

        adapterObservado.gerar(contratoPrestacaoServico(), clienteMaria(), empresaTeste());
        adapterObservado.gerar(contratoPrestacaoServico(), clienteMaria(), empresaTeste());
        adapterObservado.gerar(contratoPrestacaoServico(), clienteMaria(), empresaTeste());

        // três PDFs gerados, uma compilação só: as outras vieram do cache
        verify(adapterObservado, times(1)).compilar("PRESTACAO_SERVICO");
    }

    // ---------- helpers ----------

    private Contrato contratoPrestacaoServico() {
        return Contrato.novo("PRESTACAO_SERVICO", 1L, 1L);   // o nome do tipo = o nome do .jrxml em maiúsculas
    }

    private Cliente clienteMaria() {
        Cliente c = new Cliente();
        c.setNomeCompleto("MARIA DA SILVA");
        c.setCpf("12345678909");
        c.setRg("1234567");
        c.setOrgaoEmissor("SSP");
        c.setNaturalidade("São Paulo");
        return c;
    }

    private Tenant empresaTeste() {
        return new Tenant(1L, "Empresa Teste", "11222333000181", true);
    }

    private String extrairTexto(byte[] pdf) throws IOException {
        try (PDDocument documento = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(documento);
        }
    }
}
