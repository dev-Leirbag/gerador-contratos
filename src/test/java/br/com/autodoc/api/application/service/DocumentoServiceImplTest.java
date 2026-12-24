package br.com.autodoc.api.application.service;

import br.com.autodoc.api.adapters.in.web.dto.ClienteDTO;
import br.com.autodoc.api.adapters.in.web.dto.DadosExtraidosDTO;
import br.com.autodoc.api.adapters.in.web.mapper.ClienteDTOMapper;
import br.com.autodoc.api.application.domain.CampoExtraido;
import br.com.autodoc.api.application.domain.Cliente;
import br.com.autodoc.api.application.domain.DadosExtraidos;
import br.com.autodoc.api.application.domain.Tenant;
import br.com.autodoc.api.application.domain.TipoDocumento;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.domain.exceptions.RevisaoNecessariaException;
import br.com.autodoc.api.application.ports.out.ClienteRepositoryPort;
import br.com.autodoc.api.application.ports.out.ExtracaoDocumentoPort;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class DocumentoServiceImplTest {

    ExtracaoDocumentoPort extracaoDocumentoPort = mock(ExtracaoDocumentoPort.class);
    ClienteRepositoryPort clienteRepositoryPort = mock(ClienteRepositoryPort.class);
    TenantRepositoryPort tenantRepositoryPort = mock(TenantRepositoryPort.class);
    Clock hoje = Clock.fixed(Instant.parse("2026-09-29T12:00:00Z"), ZoneOffset.UTC);
    DocumentoServiceImpl service = new DocumentoServiceImpl(extracaoDocumentoPort, new LimiteDeExtracoes(hoje),
            clienteRepositoryPort, tenantRepositoryPort, Mappers.getMapper(ClienteDTOMapper.class));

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

    // ---------- o cadastro automático ----------

    @Test
    void leituraConfiavelCadastraComONomeDaMaeAConferir() {
        empresa(true);
        when(extracaoDocumentoPort.extrair(any(), any())).thenReturn(rgBemLido(98));
        when(clienteRepositoryPort.salvar(any(Cliente.class))).thenAnswer(chamada -> chamada.getArgument(0));

        ClienteDTO cliente = service.cadastrarAPartirDoDocumento(jpeg, null, TipoDocumento.RG, 1L);

        assertEquals("MARIA DA SILVA", cliente.getNomeCompleto());
        assertEquals("52998224725", cliente.getCpf());
        assertEquals(LocalDate.of(1990, 5, 21), cliente.getDataNascimento());
        assertEquals(LocalDate.of(2020, 1, 1), cliente.getDataEmissao());
        assertNull(cliente.getDataValidade());                  // o RG não tem validade
        assertEquals("ANA DA SILVA", cliente.getNomeMae());
        assertFalse(cliente.getNomeMaeConferido());
        verify(clienteRepositoryPort).salvar(argThat(salvo -> salvo.getTenantId().equals(1L)));
    }

    @Test
    void leituraComAlgoARevisarNaoCadastraEDevolveOsDados() {
        empresa(true);
        when(extracaoDocumentoPort.extrair(any(), any())).thenReturn(rgBemLido(80));    // o CPF com pouca confiança

        RevisaoNecessariaException exception = assertThrows(RevisaoNecessariaException.class,
                () -> service.cadastrarAPartirDoDocumento(jpeg, null, TipoDocumento.RG, 1L));

        assertEquals(List.of("cpf"), exception.getCamposParaRevisar());
        assertEquals("MARIA DA SILVA", exception.getDadosLidos().nomeCompleto().valor());
        verify(clienteRepositoryPort, never()).salvar(any());
    }

    @Test
    void cpfQueJaExisteNaEmpresaNaoCadastra() {
        empresa(true);
        when(extracaoDocumentoPort.extrair(any(), any())).thenReturn(rgBemLido(98));
        when(clienteRepositoryPort.existeCpf("52998224725", 1L)).thenReturn(true);

        assertThrows(RegraNegocioException.class,
                () -> service.cadastrarAPartirDoDocumento(jpeg, null, TipoDocumento.RG, 1L));

        verify(clienteRepositoryPort, never()).salvar(any());
    }

    @Test
    void empresaInativaNaoGastaLeituraDoOcr() {
        empresa(false);

        assertThrows(RegraNegocioException.class,
                () -> service.cadastrarAPartirDoDocumento(jpeg, null, TipoDocumento.RG, 1L));

        verifyNoInteractions(extracaoDocumentoPort);
    }

    // ---------- helpers ----------

    private void empresa(boolean ativa) {
        when(tenantRepositoryPort.buscarPorId(1L))
                .thenReturn(Optional.of(new Tenant(1L, "Empresa Teste", "11222333000181", ativa)));
    }

    private DadosExtraidos rgBemLido(double confiancaDoCpf) {
        return new DadosExtraidos(CampoExtraido.de("MARIA DA SILVA", 98), CampoExtraido.de("52998224725", confiancaDoCpf),
                CampoExtraido.de("1234567", 98), CampoExtraido.de("SSP/SP", 98),
                CampoExtraido.de("1990-05-21", 98), CampoExtraido.de("2020-01-01", 98), CampoExtraido.vazio(),
                CampoExtraido.paraRevisar("ANA DA SILVA", 98), CampoExtraido.de("SAO PAULO - SP", 98));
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
