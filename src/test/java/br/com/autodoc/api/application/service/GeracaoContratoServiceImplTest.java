package br.com.autodoc.api.application.service;

import br.com.autodoc.api.adapters.in.web.dto.ContratoDTO;
import br.com.autodoc.api.adapters.in.web.dto.LinkDownloadDTO;
import br.com.autodoc.api.adapters.in.web.mapper.ContratoDTOMapper;
import br.com.autodoc.api.application.domain.Cliente;
import br.com.autodoc.api.application.domain.Contrato;
import br.com.autodoc.api.application.domain.StatusContrato;
import br.com.autodoc.api.application.domain.Tenant;
import br.com.autodoc.api.application.domain.VersaoPdf;
import br.com.autodoc.api.application.domain.exceptions.RecursoNaoEncontradoException;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.ArmazenamentoArquivoPort;
import br.com.autodoc.api.application.ports.out.ClienteRepositoryPort;
import br.com.autodoc.api.application.ports.out.ContratoRepositoryPort;
import br.com.autodoc.api.application.ports.out.FilaDeGeracaoPort;
import br.com.autodoc.api.application.ports.out.GeradorPdfPort;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class GeracaoContratoServiceImplTest {

    ContratoRepositoryPort contratoRepositoryPort = mock(ContratoRepositoryPort.class);
    ClienteRepositoryPort clienteRepositoryPort = mock(ClienteRepositoryPort.class);
    TenantRepositoryPort tenantRepositoryPort = mock(TenantRepositoryPort.class);
    GeradorPdfPort geradorPdfPort = mock(GeradorPdfPort.class);
    ArmazenamentoArquivoPort armazenamentoArquivoPort = mock(ArmazenamentoArquivoPort.class);
    FilaDeGeracaoPort filaDeGeracaoPort = mock(FilaDeGeracaoPort.class);
    // "Hoje" congelado em 29/09/2026: as datas dos clientes nos testes são relativas a esse dia
    Clock clock = Clock.fixed(Instant.parse("2026-09-29T12:00:00Z"), ZoneOffset.UTC);
    GeracaoContratoServiceImpl service = new GeracaoContratoServiceImpl(contratoRepositoryPort, clienteRepositoryPort,
            tenantRepositoryPort, geradorPdfPort, armazenamentoArquivoPort, filaDeGeracaoPort, clock,
            Mappers.getMapper(ContratoDTOMapper.class));

    // O status do contrato no momento de cada salvar (o objeto é o mesmo, então o captor só veria o último)
    List<StatusContrato> statusSalvos = new ArrayList<>();

    // ---------------------------------------------------------------- gerar

    @Test
    void salvaComoGerandoAntesDeEnfileirarENaoGeraOPdfNaHora() {
        prepararContrato(StatusContrato.PENDENTE, tenantAtivo(), clienteAdulto());
        doAnswer(chamada -> {
            assertEquals(List.of(StatusContrato.GERANDO), statusSalvos);   // o consumidor já precisa achar GERANDO no banco
            return null;
        }).when(filaDeGeracaoPort).publicar(42L, 3L);

        ContratoDTO resultado = service.gerar(42L, 3L);

        assertEquals(StatusContrato.GERANDO, resultado.getStatus());
        assertEquals("Maria da Silva", resultado.getClienteNome());
        verify(filaDeGeracaoPort).publicar(42L, 3L);
        verifyNoInteractions(geradorPdfPort, armazenamentoArquivoPort);
    }

    @Test
    void contratoComErroPodeSerEnfileiradoDeNovo() {
        prepararContrato(StatusContrato.ERRO, tenantAtivo(), clienteAdulto());

        ContratoDTO resultado = service.gerar(42L, 3L);

        assertEquals(StatusContrato.GERANDO, resultado.getStatus());
        assertNull(resultado.getMotivoErro());   // o motivo do erro anterior é apagado
    }

    @Test
    void filaForaDoArDeixaOContratoComoErroComOMotivo() {
        prepararContrato(StatusContrato.PENDENTE, tenantAtivo(), clienteAdulto());
        doThrow(new IllegalStateException("fila fora do ar")).when(filaDeGeracaoPort).publicar(42L, 3L);

        ContratoDTO resultado = service.gerar(42L, 3L);

        assertEquals(StatusContrato.ERRO, resultado.getStatus());
        assertEquals("Não foi possível enfileirar a geração do PDF. Tente novamente.", resultado.getMotivoErro());
        assertEquals("Maria da Silva", resultado.getClienteNome());
        assertEquals(List.of(StatusContrato.GERANDO, StatusContrato.ERRO), statusSalvos);
    }

    @Test
    void seAConfirmacaoSePerdeuMasOPdfFoiGeradoOContratoContinuaGerado() {
        prepararContrato(StatusContrato.PENDENTE, tenantAtivo(), clienteAdulto());
        when(contratoRepositoryPort.buscarPorId(42L, 3L))
                .thenReturn(Optional.of(contrato(StatusContrato.PENDENTE)), Optional.of(contrato(StatusContrato.GERADO)));
        doThrow(new IllegalStateException("sem confirmação")).when(filaDeGeracaoPort).publicar(42L, 3L);

        assertEquals(StatusContrato.GERADO, service.gerar(42L, 3L).getStatus());
        assertEquals(List.of(StatusContrato.GERANDO), statusSalvos);
    }

    @Test
    void empresaInativaNaoGeraENaoMudaOContrato() {
        prepararContrato(StatusContrato.PENDENTE, tenantInativo(), clienteAdulto());

        assertThrows(RegraNegocioException.class, () -> service.gerar(42L, 3L));

        verify(contratoRepositoryPort, never()).salvar(any());
        verifyNoInteractions(filaDeGeracaoPort);
    }

    @Test
    void clienteMenorDeIdadeNaoGeraENaoMudaOContrato() {
        prepararContrato(StatusContrato.PENDENTE, tenantAtivo(), clienteNascidoEm(LocalDate.of(2016, 1, 1)));

        assertThrows(RegraNegocioException.class, () -> service.gerar(42L, 3L));

        verify(contratoRepositoryPort, never()).salvar(any());
        verifyNoInteractions(filaDeGeracaoPort);
    }

    @Test
    void contratoJaGeradoNaoEGeradoDeNovo() {
        prepararContrato(StatusContrato.GERADO, tenantAtivo(), clienteAdulto());

        assertThrows(RegraNegocioException.class, () -> service.gerar(42L, 3L));

        verifyNoInteractions(filaDeGeracaoPort);
    }

    @Test
    void contratoDeOutraEmpresaNaoEEncontrado() {
        when(contratoRepositoryPort.buscarPorId(42L, 3L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.gerar(42L, 3L));
    }

    // ---------------------------------------------------------------- processar (chamado pela fila)

    @Test
    void geraOPdfGuardaNoArmazenamentoEConclui() {
        prepararContrato(StatusContrato.GERANDO, tenantAtivo(), clienteAdulto());
        when(geradorPdfPort.gerar(any(), any(), any())).thenReturn(new byte[]{1, 2, 3});

        service.processar(42L, 3L);

        verify(armazenamentoArquivoPort).salvar("tenants/3/contratos/42.pdf", new byte[]{1, 2, 3}, "application/pdf");
        assertEquals(List.of(StatusContrato.GERADO), statusSalvos);
    }

    @Test
    void mensagemRepetidaEIgnorada() {
        prepararContrato(StatusContrato.GERADO, tenantAtivo(), clienteAdulto());

        service.processar(42L, 3L);

        verifyNoInteractions(geradorPdfPort, armazenamentoArquivoPort);
        verify(contratoRepositoryPort, never()).salvar(any());
    }

    @Test
    void falhaNoPdfDeixaOContratoComoErro() {
        prepararContrato(StatusContrato.GERANDO, tenantAtivo(), clienteAdulto());
        when(geradorPdfPort.gerar(any(), any(), any())).thenThrow(new IllegalStateException("falhou"));

        service.processar(42L, 3L);

        verifyNoInteractions(armazenamentoArquivoPort);
        assertEquals(List.of(StatusContrato.ERRO), statusSalvos);
    }

    @Test
    void falhaAoGuardarOArquivoTambemDeixaOContratoComoErro() {
        prepararContrato(StatusContrato.GERANDO, tenantAtivo(), clienteAdulto());
        when(geradorPdfPort.gerar(any(), any(), any())).thenReturn(new byte[]{1});
        doThrow(new IllegalStateException("S3 fora do ar"))
                .when(armazenamentoArquivoPort).salvar(anyString(), any(), anyString());

        service.processar(42L, 3L);

        assertEquals(List.of(StatusContrato.ERRO), statusSalvos);
    }

    @Test
    void falhaNoBancoSaiComoExcecaoParaAFilaTentarDeNovo() {
        prepararContrato(StatusContrato.GERANDO, tenantAtivo(), clienteAdulto());
        when(geradorPdfPort.gerar(any(), any(), any())).thenReturn(new byte[]{1});
        doThrow(new IllegalStateException("banco fora do ar")).when(contratoRepositoryPort).salvar(any());

        assertThrows(IllegalStateException.class, () -> service.processar(42L, 3L));
    }

    // ---------------------------------------------------------------- registrarFalha (a fila desistiu)

    @Test
    void quandoAFilaDesisteOContratoVaiParaErro() {
        prepararContrato(StatusContrato.GERANDO, tenantAtivo(), clienteAdulto());

        service.registrarFalha(42L, 3L);

        assertEquals(List.of(StatusContrato.ERRO), statusSalvos);
    }

    @Test
    void falhaAtrasadaNaoEstragaUmContratoJaGerado() {
        prepararContrato(StatusContrato.GERADO, tenantAtivo(), clienteAdulto());

        service.registrarFalha(42L, 3L);

        verify(contratoRepositoryPort, never()).salvar(any());
    }

    // ---------------------------------------------------------------- baixar

    @Test
    void contratoGeradoDevolveOLinkQueVale10Minutos() {
        Contrato contrato = contrato(StatusContrato.GERADO);
        contrato.setChavePdf("tenants/3/contratos/42.pdf");
        when(contratoRepositoryPort.buscarPorId(42L, 3L)).thenReturn(Optional.of(contrato));
        when(armazenamentoArquivoPort.gerarLinkTemporario("tenants/3/contratos/42.pdf", Duration.ofMinutes(10)))
                .thenReturn("https://link-temporario");

        LinkDownloadDTO link = service.baixar(42L, VersaoPdf.ORIGINAL, 3L);

        assertEquals("https://link-temporario", link.url());
        assertEquals(LocalDateTime.of(2026, 9, 29, 12, 10), link.expiraEm());
    }

    @Test
    void contratoAssinadoTemAsDuasVersoes() {
        Contrato assinado = contrato(StatusContrato.ASSINADO);
        assinado.setChavePdf("original.pdf");
        assinado.setChavePdfAssinado("assinado.pdf");
        when(contratoRepositoryPort.buscarPorId(42L, 3L)).thenReturn(Optional.of(assinado));
        when(armazenamentoArquivoPort.gerarLinkTemporario("original.pdf", Duration.ofMinutes(10))).thenReturn("https://original");
        when(armazenamentoArquivoPort.gerarLinkTemporario("assinado.pdf", Duration.ofMinutes(10))).thenReturn("https://assinado");

        assertEquals("https://original", service.baixar(42L, VersaoPdf.ORIGINAL, 3L).url());
        assertEquals("https://assinado", service.baixar(42L, VersaoPdf.ASSINADO, 3L).url());
    }

    @Test
    void contratoSemAssinaturaNaoTemAVersaoAssinada() {
        Contrato gerado = contrato(StatusContrato.GERADO);
        gerado.setChavePdf("original.pdf");
        when(contratoRepositoryPort.buscarPorId(42L, 3L)).thenReturn(Optional.of(gerado));

        RegraNegocioException exception = assertThrows(RegraNegocioException.class,
                () -> service.baixar(42L, VersaoPdf.ASSINADO, 3L));

        assertEquals("Este contrato não tem um PDF assinado", exception.getMessage());
        verifyNoInteractions(armazenamentoArquivoPort);
    }

    @Test
    void contratoAindaNaoGeradoNaoTemDownload() {
        when(contratoRepositoryPort.buscarPorId(42L, 3L)).thenReturn(Optional.of(contrato(StatusContrato.PENDENTE)));

        assertThrows(RegraNegocioException.class, () -> service.baixar(42L, VersaoPdf.ORIGINAL, 3L));

        verifyNoInteractions(armazenamentoArquivoPort);
    }

    // ---------- helpers ----------

    private void prepararContrato(StatusContrato status, Tenant tenant, Cliente cliente) {
        when(contratoRepositoryPort.buscarPorId(42L, 3L)).thenReturn(Optional.of(contrato(status)));
        when(clienteRepositoryPort.buscarPorId(7L, 3L)).thenReturn(Optional.of(cliente));
        when(tenantRepositoryPort.buscarPorId(3L)).thenReturn(Optional.of(tenant));
        // o mock devolve o mesmo contrato que recebeu, como se o banco tivesse salvo
        when(contratoRepositoryPort.salvar(any(Contrato.class))).thenAnswer(chamada -> {
            Contrato salvo = chamada.getArgument(0);
            statusSalvos.add(salvo.getStatus());
            return salvo;
        });
    }

    private Contrato contrato(StatusContrato status) {
        Contrato contrato = Contrato.novo("PRESTACAO_SERVICO", 7L, 3L);
        contrato.setId(42L);
        contrato.setStatus(status);
        if (status == StatusContrato.ERRO) contrato.setMotivoErro("Não foi possível gerar o PDF. Tente novamente.");
        return contrato;
    }

    private Cliente clienteAdulto() {
        return clienteNascidoEm(LocalDate.of(1990, 5, 21));
    }

    private Cliente clienteNascidoEm(LocalDate nascimento) {
        return new Cliente(7L, "Maria da Silva", "52998224725", "1234567", "SSP",
                LocalDate.of(2020, 1, 1), LocalDate.of(2030, 1, 1), nascimento,
                "Ana da Silva", "São Paulo", 3L);
    }

    private Tenant tenantAtivo() {
        return new Tenant(3L, "Empresa Teste", "11222333000181", true);
    }

    private Tenant tenantInativo() {
        return new Tenant(3L, "Empresa Teste", "11222333000181", false);
    }
}
