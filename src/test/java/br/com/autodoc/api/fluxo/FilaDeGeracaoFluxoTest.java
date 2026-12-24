package br.com.autodoc.api.fluxo;

import br.com.autodoc.api.TesteIntegracaoBase;
import br.com.autodoc.api.adapters.fila.MensagemDeGeracao;
import br.com.autodoc.api.adapters.in.service.ClienteService;
import br.com.autodoc.api.adapters.in.service.ContratoService;
import br.com.autodoc.api.adapters.in.service.GeracaoContratoService;
import br.com.autodoc.api.adapters.in.service.TenantService;
import br.com.autodoc.api.adapters.in.web.dto.ClienteDTO;
import br.com.autodoc.api.adapters.in.web.dto.ContratoDTO;
import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;
import br.com.autodoc.api.application.domain.StatusContrato;
import br.com.autodoc.api.application.ports.out.ClienteRepositoryPort;
import br.com.autodoc.api.application.ports.out.GeradorPdfPort;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.rabbitmq.RabbitMQContainer;

import java.time.Duration;
import java.time.LocalDate;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * A geração em segundo plano com o RabbitMQ de verdade (Testcontainers).
 * Sem @Transactional: o consumidor roda em outra thread e só enxerga o que já foi gravado no banco.
 * Por isso os dados são apagados na mão, no fim de cada teste.
 */
@Testcontainers
@DirtiesContext      // fecha o contexto no fim: senão, ele ficaria tentando reconectar num RabbitMQ que já foi apagado
@TestPropertySource(properties = {
        "app.fila.provider=rabbitmq",
        "app.fila.falhas.intervalo-inicial-ms=100",
        "spring.rabbitmq.listener.simple.retry.initial-interval=100ms"      // para o teste não esperar os 2 s de produção
})
class FilaDeGeracaoFluxoTest extends TesteIntegracaoBase {

    @Container
    @ServiceConnection
    static RabbitMQContainer rabbitmq = new RabbitMQContainer("rabbitmq:4-management-alpine");

    // São os beans de verdade, mas dá para fazer um método falhar e contar quantas vezes foi chamado
    @MockitoSpyBean
    ClienteRepositoryPort clienteRepositoryPort;

    @MockitoSpyBean
    GeradorPdfPort geradorPdfPort;

    @Autowired
    TenantService tenantService;

    @Autowired
    ClienteService clienteService;

    @Autowired
    ContratoService contratoService;

    @Autowired
    GeracaoContratoService geracaoContratoService;

    @Autowired
    RabbitTemplate rabbitTemplate;

    @Autowired
    JdbcTemplate jdbcTemplate;

    private Long empresaId;
    private Long contratoId;

    @BeforeEach
    void prepararContratoPendente() {
        TenantDTO empresa = new TenantDTO();
        empresa.setNomeFantasia("Empresa da Fila");
        empresa.setCnpj("11444777000161");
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
        contratoId = contratoService.criar(contrato, empresaId).getId();
    }

    @AfterEach
    void apagarOsDados() {
        reset(clienteRepositoryPort, geradorPdfPort);
        jdbcTemplate.update("DELETE FROM tb_contrato WHERE tenant_id = ?", empresaId);
        jdbcTemplate.update("DELETE FROM tb_cliente WHERE tenant_id = ?", empresaId);
        jdbcTemplate.update("DELETE FROM tb_tenant WHERE id = ?", empresaId);
    }

    @Test
    void respondeGerandoNaHoraEOContratoViraGeradoSozinho() {
        ContratoDTO resposta = geracaoContratoService.gerar(contratoId, empresaId);

        assertEquals(StatusContrato.GERANDO, resposta.getStatus());
        esperarStatus(StatusContrato.GERADO);
    }

    @Test
    void mensagemRepetidaNaoGeraOPdfDeNovo() {
        geracaoContratoService.gerar(contratoId, empresaId);
        esperarStatus(StatusContrato.GERADO);
        clearInvocations(geradorPdfPort);

        rabbitTemplate.convertAndSend("", MensagemDeGeracao.FILA, new MensagemDeGeracao(contratoId, empresaId));

        // espera um pouco, para dar tempo de o consumidor receber a repetida, e confere que nada foi gerado
        await().during(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> verify(geradorPdfPort, never()).gerar(any(), any(), any()));
        assertEquals(StatusContrato.GERADO, status());
    }

    @Test
    void depoisDeTresTentativasOContratoVaiParaErro() {
        contratoGerando();
        clearInvocations(clienteRepositoryPort);
        doThrow(new IllegalStateException("banco fora do ar")).when(clienteRepositoryPort).buscarPorId(any(), any());

        rabbitTemplate.convertAndSend("", MensagemDeGeracao.FILA, new MensagemDeGeracao(contratoId, empresaId));

        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> assertEquals("ERRO", statusNoBanco()));
        verify(clienteRepositoryPort, times(3)).buscarPorId(any(), any());
    }

    @Test
    void mensagemIlegivelNaoTravaAFila() {
        MessageProperties propriedades = new MessageProperties();
        propriedades.setContentType("application/json");
        rabbitTemplate.send("", MensagemDeGeracao.FILA, new Message("isto não é JSON".getBytes(), propriedades));

        geracaoContratoService.gerar(contratoId, empresaId);

        esperarStatus(StatusContrato.GERADO);
        // e ela não fica dando voltas na fila de falhas
        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            assertEquals(0, mensagensNa(MensagemDeGeracao.FILA));
            assertEquals(0, mensagensNa(MensagemDeGeracao.FILA_DE_FALHAS));
        });
    }

    // ---------- helpers ----------

    private void esperarStatus(StatusContrato esperado) {
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertEquals(esperado, status()));
    }

    private StatusContrato status() {
        return contratoService.buscarPorId(contratoId, empresaId).getStatus();
    }

    // direto no banco: no teste da falha, o service não consegue buscar o cliente
    private String statusNoBanco() {
        return jdbcTemplate.queryForObject("SELECT status FROM tb_contrato WHERE id = ?", String.class, contratoId);
    }

    private void contratoGerando() {
        jdbcTemplate.update("UPDATE tb_contrato SET status = 'GERANDO' WHERE id = ?", contratoId);
    }

    // conta também a mensagem que está nas mãos do consumidor, ainda sem confirmação
    private int mensagensNa(String fila) {
        try {
            String saida = rabbitmq.execInContainer("rabbitmqctl", "-q", "list_queues", "name", "messages", "--no-table-headers").getStdout();
            return saida.lines().filter(linha -> linha.split("\\s+")[0].equals(fila))
                    .mapToInt(linha -> Integer.parseInt(linha.split("\\s+")[1])).findFirst().orElseThrow();
        } catch (Exception e) {
            throw new IllegalStateException("Não foi possível contar as mensagens da fila " + fila, e);
        }
    }
}
