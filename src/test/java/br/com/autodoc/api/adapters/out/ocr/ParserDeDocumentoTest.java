package br.com.autodoc.api.adapters.out.ocr;

import br.com.autodoc.api.application.domain.DadosExtraidos;
import br.com.autodoc.api.application.domain.TipoDocumento;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Sem Tesseract e sem Spring: o texto abaixo imita o que o Tesseract devolve de uma foto.
 */
class ParserDeDocumentoTest {

    // Um RG lido: o rótulo numa linha e o valor na de baixo, ou os dois na mesma linha
    String rg = """
            REGISTRO GERAL
            12.345.678-9 SSP/SP
            NOME
            Maria da Silva
            FILIAÇÃO
            Jose da Silva
            Ana da Silva
            NATURALIDADE
            Sao Paulo - SP
            CPF 529.982.247-25
            DATA DE EXPEDIÇÃO 10/03/2018
            DATA DE NASCIMENTO 21/05/1990
            """;

    @Test
    void achaOsCamposNoTextoDeUmRg() {
        DadosExtraidos dados = ParserDeDocumento.extrairCampos(rg, TipoDocumento.RG);

        assertEquals("52998224725", dados.cpf().valor());
        assertEquals("MARIA DA SILVA", dados.nomeCompleto().valor());
        assertEquals("12.345.678-9", dados.rg().valor());
        assertEquals("SSP/SP", dados.orgaoEmissor().valor());
        assertEquals("ANA DA SILVA", dados.nomeMae().valor());        // o segundo nome da filiação
        assertEquals("SAO PAULO - SP", dados.naturalidade().valor());
        assertEquals("1990-05-21", dados.dataNascimento().valor());
        assertEquals("2018-03-10", dados.dataEmissao().valor());
        assertNull(dados.dataValidade().valor());                      // o RG não tem validade
    }

    @Test
    void tudoVaiParaRevisaoPorqueOTesseractNaoDaNotaPorCampo() {
        DadosExtraidos dados = ParserDeDocumento.extrairCampos(rg, TipoDocumento.RG);

        assertEquals(80, dados.nomeCompleto().confianca());
        assertTrue(dados.nomeCompleto().precisaRevisar());
        assertTrue(dados.cpf().precisaRevisar());
    }

    @Test
    void naCnhLeAValidadeEORgDoDocDeIdentidade() {
        String cnh = """
                CARTEIRA NACIONAL DE HABILITAÇÃO
                NOME: MARIA DA SILVA
                DOC. IDENTIDADE/ORG. EMISSOR/UF
                12345678 SSP SP
                CPF 529.982.247-25
                DATA NASCIMENTO
                21/05/1990
                VALIDADE 10/03/2030
                """;

        DadosExtraidos dados = ParserDeDocumento.extrairCampos(cnh, TipoDocumento.CNH);

        assertEquals("MARIA DA SILVA", dados.nomeCompleto().valor());   // o valor na mesma linha do rótulo
        assertEquals("12345678", dados.rg().valor());
        assertEquals("SSP/SP", dados.orgaoEmissor().valor());
        assertEquals("1990-05-21", dados.dataNascimento().valor());     // a data na linha de baixo do rótulo
        assertEquals("2030-03-10", dados.dataValidade().valor());
    }

    @Test
    void comUmNomeSoNaFiliacaoNaoDaParaSaberSeEAMae() {
        String texto = rg.replace("Jose da Silva\n", "");

        assertNull(ParserDeDocumento.extrairCampos(texto, TipoDocumento.RG).nomeMae().valor());
    }

    @Test
    void naturalidadeNaoLevaADataDaColunaDoLado() {
        // o Tesseract junta na mesma linha as colunas vizinhas do documento
        String texto = rg.replace("Sao Paulo - SP", "Sao Paulo - SP 21/05/1990");

        assertEquals("SAO PAULO - SP", ParserDeDocumento.extrairCampos(texto, TipoDocumento.RG).naturalidade().valor());
    }

    @Test
    void cpfComDigitoErradoFicaComConfiancaZero() {
        String texto = rg.replace("529.982.247-25", "529.982.247-26");

        assertEquals(0, ParserDeDocumento.extrairCampos(texto, TipoDocumento.RG).cpf().confianca());
    }

    @Test
    void campoQueNaoApareceNoTextoFicaVazio() {
        String texto = rg.replace("CPF 529.982.247-25\n", "");

        DadosExtraidos dados = ParserDeDocumento.extrairCampos(texto, TipoDocumento.RG);

        assertNull(dados.cpf().valor());
        assertTrue(dados.cpf().precisaRevisar());
    }

    @Test
    void fotoIlegivelPedeOutraFoto() {
        RegraNegocioException exception = assertThrows(RegraNegocioException.class,
                () -> ParserDeDocumento.extrairCampos("REPUBLICA\nBRASIL\n", TipoDocumento.RG));

        assertTrue(exception.getMessage().startsWith("Não foi possível ler o documento"));
    }
}
