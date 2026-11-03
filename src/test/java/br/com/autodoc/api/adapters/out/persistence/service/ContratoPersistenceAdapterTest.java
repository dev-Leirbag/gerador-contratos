package br.com.autodoc.api.adapters.out.persistence.service;

import br.com.autodoc.api.TesteIntegracaoBase;
import br.com.autodoc.api.application.domain.Cliente;
import br.com.autodoc.api.application.domain.Contrato;
import br.com.autodoc.api.application.domain.StatusContrato;
import br.com.autodoc.api.application.domain.Tenant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

@Transactional
class ContratoPersistenceAdapterTest extends TesteIntegracaoBase {

    @Autowired
    private ContratoPersistenceAdapter contratoPersistenceAdapter;

    @Autowired
    private TenantPersistenceAdapter tenantPersistenceAdapter;

    @Autowired
    private ClientePersistenceAdapter clientePersistenceAdapter;

    @Test
    void listaUmContratoSalvo(){
        var tenant = tenantPersistenceAdapter.salvar(tenant("Empresa A", "11111111000111"));
        var cliente = clientePersistenceAdapter.salvar(cliente("Maria", "12345678909", tenant.getId()));
        var contrato = contratoPersistenceAdapter.salvar(contrato("Contrato 1", StatusContrato.PENDENTE, cliente.getId(), tenant.getId()));
        var contrato2 = contratoPersistenceAdapter.salvar(contrato("Contrato 2", StatusContrato.ERRO, cliente.getId(), tenant.getId()));

        var pagina = contratoPersistenceAdapter.listar(tenant.getId(), StatusContrato.PENDENTE, 0, 10);

        assertEquals(1, pagina.total());
        assertEquals(contrato.getId(), pagina.itens().get(0).getId());
        assertNotEquals(contrato2.getId(), pagina.itens().get(0).getId());
    }


    private Tenant tenant(String nomeFantasia, String cnpj) {
        Tenant t = new Tenant();
        t.setNomeFantasia(nomeFantasia);
        t.setCnpj(cnpj);
        t.setAtivo(true);
        return t;
    }

    private Contrato contrato(String tipoContrato, StatusContrato statusContrato, Long clienteId, Long tenantId) {
        Contrato c = new Contrato();
        c.setTipoContrato(tipoContrato);
        c.setStatus(statusContrato);
        c.setClienteId(clienteId);
        c.setTenantId(tenantId);
        return c;
    }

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