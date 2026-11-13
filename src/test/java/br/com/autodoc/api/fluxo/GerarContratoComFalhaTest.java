package br.com.autodoc.api.fluxo;

import br.com.autodoc.api.TesteIntegracaoBase;
import br.com.autodoc.api.adapters.in.service.ClienteService;
import br.com.autodoc.api.adapters.in.service.ContratoService;
import br.com.autodoc.api.adapters.in.service.GeracaoContratoService;
import br.com.autodoc.api.adapters.in.service.TenantService;
import br.com.autodoc.api.adapters.in.web.dto.ClienteDTO;
import br.com.autodoc.api.adapters.in.web.dto.ContratoDTO;
import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;
import br.com.autodoc.api.application.domain.StatusContrato;
import br.com.autodoc.api.application.ports.out.GeradorPdfPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;

/**
 * Os testes de falha ficam numa classe separada porque trocam o gerador de PDF por um mock que lança exceção.
 */
@Transactional       // desfaz os dados no fim de cada teste (o CNPJ é UNIQUE)
class GerarContratoComFalhaTest extends TesteIntegracaoBase {

    @MockitoBean
    GeradorPdfPort geradorPdf;     // no lugar do gerador de verdade, só nesta classe

    @Autowired
    TenantService tenantService;

    @Autowired
    ClienteService clienteService;

    @Autowired
    ContratoService contratoService;

    @Autowired
    GeracaoContratoService geracaoContratoService;

    private Long empresaId;        // o helper guarda aqui o id da empresa criada

    @BeforeEach
    void oTipoTemModelo() {
        // o mock no lugar do Jasper também responde se o tipo tem modelo (conferido na criação do contrato)
        when(geradorPdf.temModelo(any())).thenReturn(true);
    }

    @Test
    void falhaNoPdfDeixaOContratoComoErro() {
        ContratoDTO contrato = prepararContratoPendente();
        when(geradorPdf.gerar(any(), any(), any())).thenThrow(new IllegalStateException("falhou"));

        ContratoDTO resultado = geracaoContratoService.gerar(contrato.getId(), empresaId);

        assertEquals(StatusContrato.ERRO, resultado.getStatus());
        assertNotNull(resultado.getMotivoErro());
        // e ficou assim no banco
        assertEquals(StatusContrato.ERRO, contratoService.buscarPorId(contrato.getId(), empresaId).getStatus());
    }

    @Test
    void contratoComErroPodeSerGeradoDeNovo() {
        ContratoDTO contrato = prepararContratoPendente();
        when(geradorPdf.gerar(any(), any(), any())).thenThrow(new IllegalStateException("falhou"));
        geracaoContratoService.gerar(contrato.getId(), empresaId);                          // vai para ERRO

        // agora funciona. É doReturn, e não when(...): o when chamaria o mock, que ainda lança a exceção acima
        doReturn(new byte[]{1, 2, 3}).when(geradorPdf).gerar(any(), any(), any());
        ContratoDTO resultado = geracaoContratoService.gerar(contrato.getId(), empresaId);

        assertEquals(StatusContrato.GERADO, resultado.getStatus());
    }

    // ---------- helpers ----------

    // cria a empresa, um cliente adulto e um contrato PENDENTE, e guarda o id da empresa em "empresaId"
    private ContratoDTO prepararContratoPendente() {
        TenantDTO empresa = new TenantDTO();
        empresa.setNomeFantasia("Empresa Teste");
        empresa.setCnpj("11222333000181");
        empresa.setAtivo(true);
        empresaId = tenantService.cadastrar(empresa).getId();

        ClienteDTO cliente = new ClienteDTO();
        cliente.setNomeCompleto("Maria da Silva");
        cliente.setCpf("52998224725");
        cliente.setRg("1234567");
        cliente.setOrgaoEmissor("SSP");
        cliente.setDataNascimento(LocalDate.now().minusYears(30));
        cliente.setDataEmissao(LocalDate.now().minusYears(2));
        cliente.setDataValidade(LocalDate.now().plusYears(8));
        cliente.setNomeMae("Ana da Silva");
        cliente.setNaturalidade("São Paulo");
        Long clienteId = clienteService.cadastrar(cliente, empresaId).getId();

        ContratoDTO contrato = new ContratoDTO();
        contrato.setTipoContrato("PRESTACAO_SERVICO");
        contrato.setClienteId(clienteId);
        return contratoService.criar(contrato, empresaId);
    }
}
