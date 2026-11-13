package br.com.autodoc.api.application.service;

import br.com.autodoc.api.adapters.in.web.dto.DadosExtraidosDTO;
import br.com.autodoc.api.application.domain.CampoExtraido;
import br.com.autodoc.api.application.domain.DadosExtraidos;
import br.com.autodoc.api.application.domain.TipoDocumento;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.ExtracaoDocumentoPort;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class DocumentoServiceImplTest {

    ExtracaoDocumentoPort extracaoDocumentoPort = mock(ExtracaoDocumentoPort.class);
    Clock hoje = Clock.fixed(Instant.parse("2026-09-29T12:00:00Z"), ZoneOffset.UTC);
    DocumentoServiceImpl service = new DocumentoServiceImpl(extracaoDocumentoPort, new LimiteDeExtracoes(hoje));

    byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0};   // o começo de um JPEG

    @Test
    void frenteEVersoSaoLidosEJuntadosPelaMaiorConfianca() {
        // Os dois precisam ter conteúdo diferente: o Mockito compara arrays pelo conteúdo,
        // e com dois arrays iguais o segundo "when" substituiria o primeiro
        byte[] frente = jpeg.clone();
        byte[] verso = jpeg.clone();
        verso[7] = 1;
        // a frente tem o nome; o verso tem o CPF
        when(extracaoDocumentoPort.extrair(frente, TipoDocumento.RG)).thenReturn(dados("MARIA", null));
        when(extracaoDocumentoPort.extrair(verso, TipoDocumento.RG)).thenReturn(dados(null, "12345678909"));

        DadosExtraidosDTO resultado = service.extrair(frente, verso, TipoDocumento.RG, 1L);

        assertEquals("MARIA", resultado.nomeCompleto().valor());
        assertEquals("12345678909", resultado.cpf().valor());
    }

    @Test
    void semVersoLeSoAFrente() {
        when(extracaoDocumentoPort.extrair(any(), eq(TipoDocumento.CNH))).thenReturn(dados("MARIA", "12345678909"));

        service.extrair(jpeg, null, TipoDocumento.CNH, 1L);

        verify(extracaoDocumentoPort, times(1)).extrair(any(), any());
    }

    @Test
    void oCampoQuePrecisaDeRevisaoVemMarcado() {
        when(extracaoDocumentoPort.extrair(any(), any())).thenReturn(dados("MARIA", null));

        DadosExtraidosDTO resultado = service.extrair(jpeg, null, TipoDocumento.CNH, 1L);

        assertFalse(resultado.nomeCompleto().revisar());   // lido com 98%
        assertTrue(resultado.cpf().revisar());               // não foi lido
    }

    @Test
    void arquivoQueNaoEImagemNaoChamaOOcr() {
        byte[] texto = "isto é um texto".getBytes();

        assertThrows(RegraNegocioException.class, () -> service.extrair(texto, null, TipoDocumento.RG, 1L));

        verifyNoInteractions(extracaoDocumentoPort);   // nenhum crédito gasto
    }

    @Test
    void versoInvalidoTambemNaoChamaOOcrNemParaAFrente() {
        byte[] texto = "isto é um texto".getBytes();

        assertThrows(RegraNegocioException.class, () -> service.extrair(jpeg, texto, TipoDocumento.RG, 1L));

        verifyNoInteractions(extracaoDocumentoPort);
    }

    @Test
    void depoisDoLimiteDoDiaNaoChamaOOcr() {
        when(extracaoDocumentoPort.extrair(any(), any())).thenReturn(dados("MARIA", null));
        for (int i = 0; i < 25; i++) {
            service.extrair(jpeg, jpeg, TipoDocumento.RG, 1L);   // 25 RGs = 50 leituras
        }
        clearInvocations(extracaoDocumentoPort);

        assertThrows(RegraNegocioException.class, () -> service.extrair(jpeg, null, TipoDocumento.CNH, 1L));

        verifyNoInteractions(extracaoDocumentoPort);
    }

    // helper: um DadosExtraidos com o nome e o CPF informados (o resto vazio)
    private DadosExtraidos dados(String nome, String cpf) {
        CampoExtraido vazio = CampoExtraido.vazio();
        return new DadosExtraidos(
                nome == null ? vazio : CampoExtraido.de(nome, 98),
                cpf == null ? vazio : CampoExtraido.de(cpf, 98),
                vazio, vazio, vazio, vazio, vazio, vazio, vazio);
    }
}
