package br.com.autodoc.api.adapters.out.persistence.service;

import br.com.autodoc.api.TesteIntegracaoBase;
import br.com.autodoc.api.application.domain.Cliente;
import br.com.autodoc.api.application.domain.Tenant;
import br.com.autodoc.api.application.ports.out.ClienteRepositoryPort;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@Transactional
class ClientePersistenceAdapterTest extends TesteIntegracaoBase {

    @Autowired ClienteRepositoryPort clientes;
    @Autowired TenantRepositoryPort tenants;

    @Test
    void empresaNaoEnxergaClienteDeOutraEmpresa() {
        // dado: duas empresas e um cliente da empresa A
        Tenant empresaA = tenants.salvar(tenant("Empresa A", "11111111000111"));
        Tenant empresaB = tenants.salvar(tenant("Empresa B", "22222222000122"));
        Cliente cliente = clientes.salvar(cliente("Maria", "12345678909", empresaA.getId()));

        // então: a empresa A encontra, a empresa B não
        assertTrue (clientes.buscarPorId(cliente.getId(), empresaA.getId()).isPresent());
        assertFalse(clientes.buscarPorId(cliente.getId(), empresaB.getId()).isPresent());
    }

    @Test
    void mesmoCpfPodeExistirEmEmpresasDiferentes() {
        Tenant empresaA = tenants.salvar(tenant("Empresa A", "11111111000111"));
        Tenant empresaB = tenants.salvar(tenant("Empresa B", "22222222000122"));

        // o mesmo CPF nas duas empresas: nenhum dos dois salvar pode lançar erro
        Cliente daA = clientes.salvar(cliente("Maria", "12345678909", empresaA.getId()));
        Cliente daB = clientes.salvar(cliente("Maria", "12345678909", empresaB.getId()));

        // cada empresa encontra o cliente dela pelo CPF
        assertEquals(daA.getId(), clientes.buscarPorCpf("12345678909", empresaA.getId()).get().getId());
        assertEquals(daB.getId(), clientes.buscarPorCpf("12345678909", empresaB.getId()).get().getId());
    }

    @Test
    void mesmoCpfNaoPodeExistirNaMesmaEmpresa() {
        Tenant empresaA = tenants.salvar(tenant("Empresa A", "11111111000111"));

        // o mesmo CPF na mesma empresa: o segundo salvar lança erro
        clientes.salvar(cliente("Maria", "12345678909", empresaA.getId()));
        assertThrows(Exception.class, () -> clientes.salvar(cliente("João", "12345678909", empresaA.getId())));
    }

    @Test
    void buscarPorIdsNaoTrazClienteDeOutraEmpresa() {
        Tenant empresaA = tenants.salvar(tenant("Empresa A", "11111111000111"));
        Tenant empresaB = tenants.salvar(tenant("Empresa B", "22222222000122"));
        Cliente maria = clientes.salvar(cliente("Maria", "12345678909", empresaA.getId()));
        Cliente joao = clientes.salvar(cliente("João", "52998224725", empresaA.getId()));
        Cliente daB = clientes.salvar(cliente("Bruno", "12345678909", empresaB.getId()));

        List<Cliente> encontrados = clientes.buscarPorIds(List.of(maria.getId(), joao.getId(), daB.getId()), empresaA.getId());

        assertEquals(List.of("João", "Maria"), encontrados.stream().map(Cliente::getNomeCompleto).sorted().toList());
        assertTrue(clientes.buscarPorIds(List.of(), empresaA.getId()).isEmpty());   // página vazia não dá erro
    }

    // ---------- helpers: só montam objetos de teste.

    private Tenant tenant(String nomeFantasia, String cnpj) {
        Tenant t = new Tenant();
        t.setNomeFantasia(nomeFantasia);
        t.setCnpj(cnpj);
        t.setAtivo(true);
        return t;
    }

    // O banco exige TODAS estas colunas (são NOT NULL na migration V3).
    // Se esquecer alguma, o salvar() dá erro dizendo qual coluna ficou vazia.
    private Cliente cliente(String nome, String cpf, Long tenantId) {
        Cliente c = new Cliente();
        c.setNomeCompleto(nome);
        c.setCpf(cpf);
        c.setRg("1234567");
        c.setOrgaoEmissor("SSP");
        c.setDataNascimento(LocalDate.of(1990, 1, 1));
        c.setDataEmissao(LocalDate.of(2020, 1, 1));
        c.setDataValidade(LocalDate.of(2030, 1, 1));
        c.setNomeMae("Ana");
        c.setNaturalidade("São Paulo");
        c.setTenantId(tenantId);
        return c;
    }

}