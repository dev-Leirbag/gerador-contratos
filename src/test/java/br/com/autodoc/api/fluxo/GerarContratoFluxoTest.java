package br.com.autodoc.api.fluxo;

import br.com.autodoc.api.ArmazenamentoFalso;
import br.com.autodoc.api.TesteIntegracaoBase;
import br.com.autodoc.api.adapters.in.service.ClienteService;
import br.com.autodoc.api.adapters.in.service.ContratoService;
import br.com.autodoc.api.adapters.in.service.GeracaoContratoService;
import br.com.autodoc.api.adapters.in.service.TenantService;
import br.com.autodoc.api.adapters.in.web.dto.ClienteDTO;
import br.com.autodoc.api.adapters.in.web.dto.ContratoDTO;
import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;
import br.com.autodoc.api.application.domain.StatusContrato;
import br.com.autodoc.api.application.domain.VersaoPdf;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * O fluxo completo, direto pelos services: banco de verdade (Testcontainers), gerador de PDF de verdade (Jasper)
 * e o ArmazenamentoFalso no lugar do S3. Não passa pelo HTTP, então não depende de login nem de token.
 */
@Transactional       // desfaz os dados no fim de cada teste (o CNPJ é UNIQUE)
class GerarContratoFluxoTest extends TesteIntegracaoBase {

    @Autowired
    TenantService tenantService;

    @Autowired
    ClienteService clienteService;

    @Autowired
    ContratoService contratoService;

    @Autowired
    GeracaoContratoService geracaoContratoService;

    @Autowired
    ArmazenamentoFalso armazenamento;

    @Test
    void geraOContratoELiberaODownload() {
        Long empresaId = tenantService.cadastrar(novaEmpresa()).getId();
        Long clienteId = clienteService.cadastrar(clienteNascidoHa(30), empresaId).getId();
        ContratoDTO contrato = contratoService.criar(novoContrato(clienteId), empresaId);

        ContratoDTO resposta = geracaoContratoService.gerar(contrato.getId(), empresaId);
        ContratoDTO gerado = contratoService.buscarPorId(contrato.getId(), empresaId);

        assertEquals(StatusContrato.GERANDO, resposta.getStatus());     // o que o usuário recebe na hora
        assertEquals(StatusContrato.GERADO, gerado.getStatus());        // como fica depois que a fila processa
        assertTrue(armazenamento.contem("tenants/" + empresaId + "/contratos/" + contrato.getId() + ".pdf"));
        assertNotNull(geracaoContratoService.baixar(contrato.getId(), VersaoPdf.ORIGINAL, empresaId).url());
        assertEquals("Maria da Silva", gerado.getClienteNome());
        assertEquals("Maria da Silva",
                contratoService.listar(empresaId, null, 0, 20).itens().get(0).getClienteNome());
    }

    @Test
    void clienteComRgSemValidadeEhCadastradoEGeraOContrato() {
        Long empresaId = tenantService.cadastrar(novaEmpresa()).getId();
        ClienteDTO clienteComRg = clienteNascidoHa(30);
        clienteComRg.setDataValidade(null);
        ClienteDTO cliente = clienteService.cadastrar(clienteComRg, empresaId);
        ContratoDTO contrato = contratoService.criar(novoContrato(cliente.getId()), empresaId);

        geracaoContratoService.gerar(contrato.getId(), empresaId);
        ContratoDTO gerado = contratoService.buscarPorId(contrato.getId(), empresaId);

        assertNull(clienteService.buscarPorId(cliente.getId(), empresaId).getDataValidade());
        assertEquals(StatusContrato.GERADO, gerado.getStatus());
    }

    @Test
    void clienteQueVirouMenorNaoGeraContratoEEleContinuaPendente() {
        Long empresaId = tenantService.cadastrar(novaEmpresa()).getId();
        ClienteDTO cliente = clienteService.cadastrar(clienteNascidoHa(30), empresaId);
        ContratoDTO contrato = contratoService.criar(novoContrato(cliente.getId()), empresaId);

        // o cadastro do cliente é corrigido (data de nascimento) e ele passa a ser menor de idade
        clienteService.atualizar(cliente.getId(), clienteNascidoHa(10), empresaId);

        assertThrows(RegraNegocioException.class,
                () -> geracaoContratoService.gerar(contrato.getId(), empresaId));
        assertEquals(StatusContrato.PENDENTE, contratoService.buscarPorId(contrato.getId(), empresaId).getStatus());
    }

    @Test
    void contratoAindaNaoGeradoNaoTemDownload() {
        Long empresaId = tenantService.cadastrar(novaEmpresa()).getId();
        Long clienteId = clienteService.cadastrar(clienteNascidoHa(30), empresaId).getId();
        ContratoDTO contrato = contratoService.criar(novoContrato(clienteId), empresaId);

        assertThrows(RegraNegocioException.class,
                () -> geracaoContratoService.baixar(contrato.getId(), VersaoPdf.ORIGINAL, empresaId));
    }

    // ---------- helpers: só montam objetos de teste ----------

    private TenantDTO novaEmpresa() {
        TenantDTO t = new TenantDTO();
        t.setNomeFantasia("Empresa Teste");
        t.setCnpj("11222333000181");
        t.setAtivo(true);
        return t;
    }

    private ContratoDTO novoContrato(Long clienteId) {
        ContratoDTO c = new ContratoDTO();
        c.setTipoContrato("PRESTACAO_SERVICO");
        c.setClienteId(clienteId);
        return c;
    }

    // um cliente com todos os campos obrigatórios, nascido há N anos
    private ClienteDTO clienteNascidoHa(int anos) {
        ClienteDTO c = new ClienteDTO();
        c.setNomeCompleto("Maria da Silva");
        c.setCpf("52998224725");
        c.setRg("1234567");
        c.setOrgaoEmissor("SSP");
        c.setDataNascimento(LocalDate.now().minusYears(anos));
        c.setDataEmissao(LocalDate.now().minusYears(2));
        c.setDataValidade(LocalDate.now().plusYears(8));
        c.setNomeMae("Ana da Silva");
        c.setNaturalidade("São Paulo");
        return c;
    }
}
