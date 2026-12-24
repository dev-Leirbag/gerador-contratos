package br.com.autodoc.api.application.service;

import br.com.autodoc.api.adapters.in.web.dto.ContratoDTO;
import br.com.autodoc.api.adapters.in.web.mapper.ContratoDTOMapper;
import br.com.autodoc.api.application.domain.Cliente;
import br.com.autodoc.api.application.domain.Contrato;
import br.com.autodoc.api.application.domain.Pagina;
import br.com.autodoc.api.application.domain.StatusContrato;
import br.com.autodoc.api.application.domain.Tenant;
import br.com.autodoc.api.application.domain.Usuario;
import br.com.autodoc.api.application.domain.exceptions.RecursoNaoEncontradoException;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.ArmazenamentoArquivoPort;
import br.com.autodoc.api.application.ports.out.ClienteRepositoryPort;
import br.com.autodoc.api.application.ports.out.ContratoRepositoryPort;
import br.com.autodoc.api.application.ports.out.GeradorPdfPort;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;
import br.com.autodoc.api.application.ports.out.UsuarioRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class ContratoServiceImplTest {

    static final byte[] PDF_ASSINADO = "%PDF-1.7 contrato assinado".getBytes();

    ContratoRepositoryPort contratoRepositoryPort = mock(ContratoRepositoryPort.class);
    TenantRepositoryPort tenantRepositoryPort = mock(TenantRepositoryPort.class);
    ClienteRepositoryPort clienteRepositoryPort = mock(ClienteRepositoryPort.class);
    UsuarioRepositoryPort usuarioRepositoryPort = mock(UsuarioRepositoryPort.class);
    GeradorPdfPort geradorPdfPort = mock(GeradorPdfPort.class);
    ArmazenamentoArquivoPort armazenamentoArquivoPort = mock(ArmazenamentoArquivoPort.class);
    // "Hoje" congelado em 29/09/2026: as datas dos clientes nos testes são relativas a esse dia
    Clock clock = Clock.fixed(Instant.parse("2026-09-29T12:00:00Z"), ZoneOffset.UTC);
    ContratoServiceImpl service = new ContratoServiceImpl(contratoRepositoryPort,
            clienteRepositoryPort,
            tenantRepositoryPort,
            usuarioRepositoryPort,
            geradorPdfPort,
            armazenamentoArquivoPort,
            clock,
            Mappers.getMapper(ContratoDTOMapper.class));

    @BeforeEach
    void todoTipoTemModelo() {
        // nos testes, o tipo do contrato tem modelo, a não ser no teste que diz o contrário
        when(geradorPdfPort.temModelo(any())).thenReturn(true);
    }

    // ---------------------------------------------------------------- criar

    @Test
    void consegueSalvarContrato(){
        // dado
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        when(clienteRepositoryPort.buscarPorId(1L, 1L)).thenReturn(Optional.of(clienteAtivo()));
        // o mock devolve o mesmo contrato que recebeu, como se o banco tivesse salvo
        when(contratoRepositoryPort.salvar(any(Contrato.class))).thenAnswer(chamada -> chamada.getArgument(0));

        // quando
        ContratoDTO resultado = service.criar(dto(), 1L);

        // então: a resposta
        assertEquals(StatusContrato.PENDENTE, resultado.getStatus());
        assertEquals("Teste", resultado.getTipoContrato());
        assertEquals(1L, resultado.getClienteId());
        assertEquals("Maria da Silva", resultado.getClienteNome());

        // então: o que foi mandado salvar
        ArgumentCaptor<Contrato> salvo = ArgumentCaptor.forClass(Contrato.class);
        verify(contratoRepositoryPort).salvar(salvo.capture());
        assertEquals(1L, salvo.getValue().getTenantId());
        assertEquals(StatusContrato.PENDENTE, salvo.getValue().getStatus());
    }

    @Test
    void naoSalvaContratoDeTipoSemModelo(){
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        when(clienteRepositoryPort.buscarPorId(1L, 1L)).thenReturn(Optional.of(clienteAtivo()));
        when(geradorPdfPort.temModelo("Teste")).thenReturn(false);

        RegraNegocioException exception = assertThrows(RegraNegocioException.class, () -> service.criar(dto(), 1L));

        assertEquals("Não existe modelo para o tipo de contrato Teste", exception.getMessage());
        verify(contratoRepositoryPort, never()).salvar(any());
    }

    @Test
    void naoSalvaComEmpresaInativa(){
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantInativo()));

        RegraNegocioException exception = assertThrows(
                RegraNegocioException.class,
                () -> service.criar(dto(), 1L));

        verify(contratoRepositoryPort, never()).salvar(any());
        verifyNoInteractions(clienteRepositoryPort);   // nem chegou a procurar o cliente
        assertEquals("A empresa esta inativa", exception.getMessage());
    }

    @Test
    void naoSalvaComEmpresaNaoEncontrada(){
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.empty());

        assertThrows(RegraNegocioException.class, () -> service.criar(dto(), 1L));

        verify(contratoRepositoryPort, never()).salvar(any());
    }

    @Test
    void naoSalvaComClienteNaoEncontrado(){
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        when(clienteRepositoryPort.buscarPorId(1L, 1L)).thenReturn(Optional.empty());

        assertThrows(RegraNegocioException.class, () -> service.criar(dto(), 1L));

        verify(contratoRepositoryPort, never()).salvar(any());
    }

    @Test
    void naoSalvaComClienteMenorDeIdade(){
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        // nascido em 01/01/2015: tem 11 anos em 29/09/2026
        when(clienteRepositoryPort.buscarPorId(1L, 1L))
                .thenReturn(Optional.of(cliente(LocalDate.of(2015, 1, 1), LocalDate.of(2030, 1, 1))));

        RegraNegocioException exception = assertThrows(RegraNegocioException.class, () -> service.criar(dto(), 1L));

        assertEquals("O cliente precisa ser maior de idade", exception.getMessage());
        verify(contratoRepositoryPort, never()).salvar(any());
    }

    @Test
    void naoSalvaComDocumentoDoClienteVencido(){
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        // o documento venceu ontem (28/09/2026)
        when(clienteRepositoryPort.buscarPorId(1L, 1L))
                .thenReturn(Optional.of(cliente(LocalDate.of(1990, 1, 1), LocalDate.of(2026, 9, 28))));

        RegraNegocioException exception = assertThrows(RegraNegocioException.class, () -> service.criar(dto(), 1L));

        assertEquals("O documento do cliente está vencido", exception.getMessage());
        verify(contratoRepositoryPort, never()).salvar(any());
    }

    // ---------------------------------------------------------------- buscarPorId

    @Test
    void buscaContratoDaEmpresa(){
        when(contratoRepositoryPort.buscarPorId(10L, 1L)).thenReturn(Optional.of(contratoPendente(10L)));
        when(clienteRepositoryPort.buscarPorId(1L, 1L)).thenReturn(Optional.of(clienteAtivo()));

        ContratoDTO resultado = service.buscarPorId(10L, 1L);

        assertEquals("Maria da Silva", resultado.getClienteNome());

        assertEquals(10L, resultado.getId());
        assertEquals(StatusContrato.PENDENTE, resultado.getStatus());
    }

    @Test
    void buscarContratoInexistenteOuDeOutraEmpresaDevolveNaoEncontrado(){
        // para a empresa 1, o contrato 99 não existe (pode ser de outra empresa: a resposta é a mesma)
        when(contratoRepositoryPort.buscarPorId(99L, 1L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.buscarPorId(99L, 1L));
    }

    // ---------------------------------------------------------------- listar

    @Test
    void listaConvertendoCadaContratoEMantendoOsDadosDaPagina(){
        when(contratoRepositoryPort.listar(1L, StatusContrato.PENDENTE, 0, 10))
                .thenReturn(new Pagina<>(List.of(contratoPendente(10L), contratoPendente(11L)), 0, 10, 2L));

        Pagina<ContratoDTO> resultado = service.listar(1L, StatusContrato.PENDENTE, 0, 10);

        assertEquals(2, resultado.itens().size());
        assertEquals(10L, resultado.itens().get(0).getId());
        assertEquals(11L, resultado.itens().get(1).getId());
        assertEquals(0, resultado.pagina());
        assertEquals(10, resultado.tamanho());
        assertEquals(2L, resultado.total());
    }

    @Test
    void listaComONomeDoClienteFazendoUmaConsultaSo(){
        // dois contratos da Maria (cliente 1) e um do João (cliente 2)
        Contrato contratoDoJoao = Contrato.novo("PRESTACAO_SERVICO", 2L, 1L);
        contratoDoJoao.setId(12L);
        when(contratoRepositoryPort.listar(1L, null, 0, 10))
                .thenReturn(new Pagina<>(List.of(contratoPendente(10L), contratoPendente(11L), contratoDoJoao), 0, 10, 3L));
        when(clienteRepositoryPort.buscarPorIds(Set.of(1L, 2L), 1L))
                .thenReturn(List.of(clienteComNome(1L, "Maria da Silva"), clienteComNome(2L, "João Souza")));

        Pagina<ContratoDTO> resultado = service.listar(1L, null, 0, 10);

        assertEquals(List.of("Maria da Silva", "Maria da Silva", "João Souza"),
                resultado.itens().stream().map(ContratoDTO::getClienteNome).toList());
        verify(clienteRepositoryPort, times(1)).buscarPorIds(any(), any());
        verify(clienteRepositoryPort, never()).buscarPorId(any(), any());   // nenhuma consulta por contrato
    }

    @Test
    void listarSemStatusRepassaNullParaAPort(){
        when(contratoRepositoryPort.listar(1L, null, 0, 10))
                .thenReturn(new Pagina<>(List.of(), 0, 10, 0L));

        Pagina<ContratoDTO> resultado = service.listar(1L, null, 0, 10);

        assertEquals(0, resultado.itens().size());
        verify(contratoRepositoryPort).listar(1L, null, 0, 10);
    }

    // ---------------------------------------------------------------- cancelar

    @Test
    void cancelaContratoPendenteESalva(){
        Contrato pendente = contratoPendente(10L);
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        when(contratoRepositoryPort.buscarPorId(10L, 1L)).thenReturn(Optional.of(pendente));
        when(clienteRepositoryPort.buscarPorId(1L, 1L)).thenReturn(Optional.of(clienteAtivo()));
        when(contratoRepositoryPort.salvar(any(Contrato.class))).thenAnswer(chamada -> chamada.getArgument(0));

        ContratoDTO resultado = service.cancelar(10L, 1L);

        assertEquals(StatusContrato.CANCELADO, resultado.getStatus());
        assertEquals("Maria da Silva", resultado.getClienteNome());
        verify(contratoRepositoryPort).salvar(pendente);
    }

    @Test
    void naoCancelaContratoJaAssinado(){
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        when(contratoRepositoryPort.buscarPorId(10L, 1L)).thenReturn(Optional.of(contratoAssinado(10L)));

        assertThrows(RegraNegocioException.class, () -> service.cancelar(10L, 1L));

        verify(contratoRepositoryPort, never()).salvar(any());
    }

    @Test
    void naoCancelaContratoInexistente(){
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        when(contratoRepositoryPort.buscarPorId(99L, 1L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.cancelar(99L, 1L));

        verify(contratoRepositoryPort, never()).salvar(any());
    }

    @Test
    void naoCancelaComEmpresaInativa(){
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantInativo()));

        assertThrows(RegraNegocioException.class, () -> service.cancelar(10L, 1L));

        verify(contratoRepositoryPort, never()).buscarPorId(any(), any());
        verify(contratoRepositoryPort, never()).salvar(any());
    }

    // ---------------------------------------------------------------- assinar

    @Test
    void assinaContratoGeradoESalva(){
        Contrato gerado = contratoGerado(10L);
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        when(contratoRepositoryPort.buscarPorId(10L, 1L)).thenReturn(Optional.of(gerado));
        when(clienteRepositoryPort.buscarPorId(1L, 1L)).thenReturn(Optional.of(clienteAtivo()));
        when(contratoRepositoryPort.salvar(any(Contrato.class))).thenAnswer(chamada -> chamada.getArgument(0));

        when(usuarioRepositoryPort.buscarPorIds(Set.of(5L), 1L)).thenReturn(List.of(ana()));

        ContratoDTO resultado = service.assinar(10L, PDF_ASSINADO, 5L, 1L);

        assertEquals(StatusContrato.ASSINADO, resultado.getStatus());
        assertEquals("Maria da Silva", resultado.getClienteNome());
        assertEquals("Ana", resultado.getAssinadoPor());                                    // o nome, e não o id
        assertEquals(LocalDateTime.of(2026, 9, 29, 12, 0), resultado.getAssinadoEm());      // o "agora" congelado
        verify(contratoRepositoryPort).salvar(gerado);

        // o arquivo guardado é o enviado, numa chave diferente da do original, e o hash é o dele
        verify(armazenamentoArquivoPort).salvar("tenants/1/contratos/10-assinado.pdf", PDF_ASSINADO, "application/pdf");
        assertEquals(Hash.sha256(PDF_ASSINADO), gerado.getHashPdfAssinado());
        assertEquals("tenants/1/contratos/10.pdf", gerado.getChavePdf());
    }

    @Test
    void naoAssinaDeNovoNemTrocaOPdfJaAssinado(){
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        when(contratoRepositoryPort.buscarPorId(10L, 1L)).thenReturn(Optional.of(contratoAssinado(10L)));

        assertThrows(RegraNegocioException.class, () -> service.assinar(10L, PDF_ASSINADO, 5L, 1L));

        verifyNoInteractions(armazenamentoArquivoPort);     // a prova guardada continua intacta
        verify(contratoRepositoryPort, never()).salvar(any());
    }

    @Test
    void arquivoQueNaoEhPdfEhRecusadoSemGuardarNada(){
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        when(contratoRepositoryPort.buscarPorId(10L, 1L)).thenReturn(Optional.of(contratoGerado(10L)));

        RegraNegocioException exception = assertThrows(RegraNegocioException.class,
                () -> service.assinar(10L, "um texto".getBytes(), 5L, 1L));

        assertEquals("O contrato assinado precisa ser um PDF", exception.getMessage());
        verifyNoInteractions(armazenamentoArquivoPort);
        verify(contratoRepositoryPort, never()).salvar(any());
    }

    @Test
    void listaComONomeDeQuemAssinouFazendoUmaConsultaSo(){
        when(contratoRepositoryPort.listar(1L, null, 0, 10)).thenReturn(new Pagina<>(
                List.of(contratoAssinado(10L), contratoAssinado(11L), contratoPendente(12L)), 0, 10, 3L));
        when(usuarioRepositoryPort.buscarPorIds(Set.of(5L), 1L)).thenReturn(List.of(ana()));

        List<ContratoDTO> itens = service.listar(1L, null, 0, 10).itens();

        assertEquals("Ana", itens.get(0).getAssinadoPor());
        assertEquals("Ana", itens.get(1).getAssinadoPor());
        assertNull(itens.get(2).getAssinadoPor());          // ninguém assinou
        verify(usuarioRepositoryPort, times(1)).buscarPorIds(any(), any());
    }

    @Test
    void naoAssinaContratoQueAindaEstaPendente(){
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        when(contratoRepositoryPort.buscarPorId(10L, 1L)).thenReturn(Optional.of(contratoPendente(10L)));

        assertThrows(RegraNegocioException.class, () -> service.assinar(10L, PDF_ASSINADO, 5L, 1L));

        verify(contratoRepositoryPort, never()).salvar(any());
    }

    @Test
    void naoAssinaContratoInexistente(){
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        when(contratoRepositoryPort.buscarPorId(99L, 1L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.assinar(99L, PDF_ASSINADO, 5L, 1L));

        verify(contratoRepositoryPort, never()).salvar(any());
    }

    @Test
    void naoAssinaComEmpresaInativa(){
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantInativo()));

        assertThrows(RegraNegocioException.class, () -> service.assinar(10L, PDF_ASSINADO, 5L, 1L));

        verify(contratoRepositoryPort, never()).buscarPorId(any(), any());
        verify(contratoRepositoryPort, never()).salvar(any());
    }

    // ---------------------------------------------------------------- tiposDisponiveis

    @Test
    void osTiposDisponiveisSaoOsQueTemModelo(){
        when(geradorPdfPort.tiposDisponiveis()).thenReturn(List.of("PRESTACAO_SERVICO"));

        assertEquals(List.of("PRESTACAO_SERVICO"), service.tiposDisponiveis());
    }

    // ---------------------------------------------------------------- helpers

    private Usuario ana() {
        Usuario usuario = new Usuario();
        usuario.setId(5L);
        usuario.setNome("Ana");
        return usuario;
    }

    private Cliente clienteComNome(Long id, String nomeCompleto) {
        Cliente c = clienteAtivo();
        c.setId(id);
        c.setNomeCompleto(nomeCompleto);
        return c;
    }

    private Tenant tenantAtivo(){
        return new Tenant((1L), "Empresa Teste", "11222333000181" ,true);
    }

    private Tenant tenantInativo(){
        return new Tenant((1L), "Empresa Teste", "11222333000181" ,false);
    }

    private ContratoDTO dto (){
        ContratoDTO d = new ContratoDTO();
        d.setTipoContrato("Teste");
        d.setClienteId(1L);
        d.setId(1L);
        return d;
    }

    // Um cliente que pode ter contrato em 29/09/2026: maior de idade e com o documento válido
    private Cliente clienteAtivo() {
        return cliente(LocalDate.of(1990, 1, 1), LocalDate.of(2030, 1, 1));
    }

    private Cliente cliente(LocalDate dataNascimento, LocalDate dataValidade) {
        Cliente c = new Cliente();
        c.setNomeCompleto("Maria da Silva");
        c.setCpf("12345678909");
        c.setDataNascimento(dataNascimento);
        c.setDataValidade(dataValidade);
        c.setTenantId(1L);
        return c;
    }

    // Contrato.novo já cria o contrato como PENDENTE
    private Contrato contratoPendente(Long id) {
        Contrato c = Contrato.novo("PRESTACAO_SERVICO", 1L, 1L);
        c.setId(id);
        return c;
    }

    private Contrato contratoGerado(Long id) {
        Contrato c = contratoPendente(id);
        c.iniciarGeracao();
        c.concluirGeracao("tenants/1/contratos/" + id + ".pdf", "hash-original");
        return c;
    }

    private Contrato contratoAssinado(Long id) {
        Contrato c = contratoGerado(id);
        c.marcarComoAssinado("tenants/1/contratos/" + id + "-assinado.pdf", "hash-assinado", 5L, LocalDateTime.of(2026, 9, 29, 12, 0));
        return c;
    }

}
