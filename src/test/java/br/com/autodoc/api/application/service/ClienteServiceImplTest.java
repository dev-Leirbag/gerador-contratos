package br.com.autodoc.api.application.service;

import br.com.autodoc.api.adapters.in.web.dto.ClienteDTO;
import br.com.autodoc.api.adapters.in.web.mapper.ClienteDTOMapper;
import br.com.autodoc.api.application.domain.Cliente;
import br.com.autodoc.api.application.domain.Pagina;
import br.com.autodoc.api.application.domain.Tenant;
import br.com.autodoc.api.application.domain.exceptions.RecursoNaoEncontradoException;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.ClienteRepositoryPort;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class ClienteServiceImplTest {

    ClienteRepositoryPort clienteRepositoryPort = mock(ClienteRepositoryPort.class);
    TenantRepositoryPort tenantRepositoryPort = mock(TenantRepositoryPort.class);
    ClienteServiceImpl service = new ClienteServiceImpl(clienteRepositoryPort, tenantRepositoryPort,
            Mappers.getMapper(ClienteDTOMapper.class));

    // ---------------------------------------------------------------- cadastrar

    @Test
    void naoDeixaCadastrarCpfRepetidoNaMesmaEmpresa() {

        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        when(clienteRepositoryPort.existeCpf("12345678900", 1L)).thenReturn(true);

        assertThrows(RegraNegocioException.class,
                () -> service.cadastrar(dto("12345678900"), 1L));

        verify(clienteRepositoryPort, never()).salvar(any());
    }

    @Test
    void naoDeixaCadastrarEmEmpresaInativa() {
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantInativo()));

        assertThrows(RegraNegocioException.class,
                () -> service.cadastrar(dto("12345678900"), 1L));

        verify(clienteRepositoryPort, never()).salvar(any());
    }

    @Test
    void naoDeixaCadastrarEmEmpresaNaoEncontrada() {
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.empty());

        assertThrows(RegraNegocioException.class,
                () -> service.cadastrar(dto("12345678900"), 1L));

        verify(clienteRepositoryPort, never()).salvar(any());
    }

    @Test
    void salvaOClienteComOTenantDeQuemChamou() {
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        when(clienteRepositoryPort.existeCpf("12345678900", 1L)).thenReturn(false);
        // o mock devolve o mesmo cliente que recebeu, como se o banco tivesse salvo
        when(clienteRepositoryPort.salvar(any(Cliente.class))).thenAnswer(chamada -> chamada.getArgument(0));

        ClienteDTO resultado = service.cadastrar(dto("12345678900"), 1L);

        assertEquals("12345678900", resultado.getCpf());
        assertEquals("Maria da Silva", resultado.getNomeCompleto());

        ArgumentCaptor<Cliente> salvo = ArgumentCaptor.forClass(Cliente.class);
        verify(clienteRepositoryPort).salvar(salvo.capture());
        assertEquals(1L, salvo.getValue().getTenantId());   // o DTO nem tem tenantId: vale o de quem chamou
    }

    // ---------------------------------------------------------------- buscarPorId

    @Test
    void buscaClienteDaEmpresa() {
        when(clienteRepositoryPort.buscarPorId(7L, 1L)).thenReturn(Optional.of(cliente(7L, "12345678900")));

        ClienteDTO resultado = service.buscarPorId(7L, 1L);

        assertEquals(7L, resultado.getId());
        assertEquals("12345678900", resultado.getCpf());
    }

    @Test
    void buscarClienteDeOutraEmpresaDevolveNaoEncontrado() {
        // para a empresa 1, o cliente 99 não existe (pode ser de outra empresa: a resposta é a mesma)
        when(clienteRepositoryPort.buscarPorId(99L, 1L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.buscarPorId(99L, 1L));
    }

    // ---------------------------------------------------------------- listar

    @Test
    void listaConvertendoCadaClienteEMantendoOsDadosDaPagina() {
        when(clienteRepositoryPort.listar(1L, 0, 10))
                .thenReturn(new Pagina<>(List.of(cliente(7L, "12345678900"), cliente(8L, "98765432100")), 0, 10, 2L));

        Pagina<ClienteDTO> resultado = service.listar(1L, 0, 10);

        assertEquals(2, resultado.itens().size());
        assertEquals(7L, resultado.itens().get(0).getId());
        assertEquals(8L, resultado.itens().get(1).getId());
        assertEquals(0, resultado.pagina());
        assertEquals(10, resultado.tamanho());
        assertEquals(2L, resultado.total());
    }

    // ---------------------------------------------------------------- atualizar

    @Test
    void atualizaMantendoOCpfSemConsultarDuplicidade() {
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        when(clienteRepositoryPort.buscarPorId(7L, 1L)).thenReturn(Optional.of(cliente(7L, "12345678900")));
        when(clienteRepositoryPort.salvar(any(Cliente.class))).thenAnswer(chamada -> chamada.getArgument(0));

        ClienteDTO novo = dto("12345678900");           // o mesmo CPF
        novo.setNomeCompleto("Maria Souza");            // o nome mudou

        ClienteDTO resultado = service.atualizar(7L, novo, 1L);

        assertEquals("Maria Souza", resultado.getNomeCompleto());
        verify(clienteRepositoryPort, never()).existeCpf(any(), any());   // CPF igual: não precisa conferir

        ArgumentCaptor<Cliente> salvo = ArgumentCaptor.forClass(Cliente.class);
        verify(clienteRepositoryPort).salvar(salvo.capture());
        assertEquals(7L, salvo.getValue().getId());          // mantém o id da URL
        assertEquals(1L, salvo.getValue().getTenantId());    // não muda de empresa
    }

    @Test
    void atualizaTrocandoParaUmCpfLivre() {
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        when(clienteRepositoryPort.buscarPorId(7L, 1L)).thenReturn(Optional.of(cliente(7L, "12345678900")));
        when(clienteRepositoryPort.existeCpf("11122233344", 1L)).thenReturn(false);
        when(clienteRepositoryPort.salvar(any(Cliente.class))).thenAnswer(chamada -> chamada.getArgument(0));

        ClienteDTO resultado = service.atualizar(7L, dto("11122233344"), 1L);

        assertEquals("11122233344", resultado.getCpf());
        verify(clienteRepositoryPort).salvar(any(Cliente.class));
    }

    @Test
    void naoAtualizaTrocandoParaUmCpfQueJaExisteNaEmpresa() {
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        when(clienteRepositoryPort.buscarPorId(7L, 1L)).thenReturn(Optional.of(cliente(7L, "12345678900")));
        when(clienteRepositoryPort.existeCpf("11122233344", 1L)).thenReturn(true);   // outro cliente já tem esse CPF

        assertThrows(RegraNegocioException.class,
                () -> service.atualizar(7L, dto("11122233344"), 1L));

        verify(clienteRepositoryPort, never()).salvar(any());
    }

    @Test
    void naoAtualizaClienteInexistenteOuDeOutraEmpresa() {
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        when(clienteRepositoryPort.buscarPorId(99L, 1L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.atualizar(99L, dto("12345678900"), 1L));

        verify(clienteRepositoryPort, never()).salvar(any());
    }

    @Test
    void naoAtualizaComEmpresaInativa() {
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantInativo()));

        assertThrows(RegraNegocioException.class,
                () -> service.atualizar(7L, dto("12345678900"), 1L));

        verify(clienteRepositoryPort, never()).buscarPorId(any(), any());
        verify(clienteRepositoryPort, never()).salvar(any());
    }

    // ---------------------------------------------------------------- conferência do nome da mãe

    @Test
    void editarOutroCampoNaoContaComoConferencia() {
        prepararClienteAConferir();
        ClienteDTO novo = dto("12345678900");
        novo.setNomeMae("ANA DA SILVA");                // o mesmo nome que o OCR leu
        novo.setNaturalidade("Santos - SP");

        assertFalse(service.atualizar(7L, novo, 1L).getNomeMaeConferido());
    }

    @Test
    void corrigirONomeDaMaeNaEdicaoContaComoConferencia() {
        prepararClienteAConferir();
        ClienteDTO novo = dto("12345678900");
        novo.setNomeMae("ANA DE SOUZA SILVA");

        assertTrue(service.atualizar(7L, novo, 1L).getNomeMaeConferido());
    }

    @Test
    void confereONomeDaMae() {
        prepararClienteAConferir();

        ClienteDTO resultado = service.conferirNomeMae(7L, "ANA DE SOUZA SILVA", 1L);

        assertTrue(resultado.getNomeMaeConferido());
        assertEquals("ANA DE SOUZA SILVA", resultado.getNomeMae());
        assertEquals("Maria da Silva", resultado.getNomeCompleto());     // o resto não muda
    }

    @Test
    void naoConfereClienteDeOutraEmpresa() {
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        when(clienteRepositoryPort.buscarPorId(99L, 1L)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class, () -> service.conferirNomeMae(99L, "ANA", 1L));

        verify(clienteRepositoryPort, never()).salvar(any());
    }

    // ---------------------------------------------------------------- helpers

    // Um cliente que veio do cadastro automático pelo documento
    private void prepararClienteAConferir() {
        Cliente cliente = cliente(7L, "12345678900");
        cliente.setNomeMae("ANA DA SILVA");
        cliente.setNomeMaeConferido(false);
        when(tenantRepositoryPort.buscarPorId(1L)).thenReturn(Optional.of(tenantAtivo()));
        when(clienteRepositoryPort.buscarPorId(7L, 1L)).thenReturn(Optional.of(cliente));
        when(clienteRepositoryPort.salvar(any(Cliente.class))).thenAnswer(chamada -> chamada.getArgument(0));
    }

    private Tenant tenantAtivo(){
        return new Tenant((1L), "Empresa Teste", "11222333000181" ,true);
    }

    private Tenant tenantInativo(){
        return new Tenant((1L), "Empresa Teste", "11222333000181" ,false);
    }

    private ClienteDTO dto (String cpf){
        ClienteDTO d = new ClienteDTO();
        d.setNomeCompleto("Maria da Silva");
        d.setCpf(cpf);
        return d;
    }

    // Um cliente do domínio, como se tivesse vindo do banco
    private Cliente cliente(Long id, String cpf) {
        Cliente c = new Cliente();
        c.setId(id);
        c.setNomeCompleto("Maria da Silva");
        c.setCpf(cpf);
        c.setTenantId(1L);
        return c;
    }

}
