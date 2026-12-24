package br.com.autodoc.api.application.service;

import br.com.autodoc.api.adapters.in.service.GeracaoContratoService;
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
import br.com.autodoc.api.application.ports.out.GeradorPdfPort;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;

public class GeracaoContratoServiceImpl implements GeracaoContratoService {

    // SLF4J é só uma interface de log (não é Spring), então pode ser usada no núcleo
    private static final Logger log = LoggerFactory.getLogger(GeracaoContratoServiceImpl.class);
    private static final Duration VALIDADE_DO_LINK = Duration.ofMinutes(10);

    private final ContratoRepositoryPort contratoRepositoryPort;
    private final ClienteRepositoryPort clienteRepositoryPort;
    private final TenantRepositoryPort tenantRepositoryPort;
    private final GeradorPdfPort geradorPdfPort;
    private final ArmazenamentoArquivoPort armazenamentoArquivoPort;
    private final Clock clock;
    private final ContratoDTOMapper contratoDTOMapper;

    public GeracaoContratoServiceImpl(ContratoRepositoryPort contratoRepositoryPort, ClienteRepositoryPort clienteRepositoryPort,
                                      TenantRepositoryPort tenantRepositoryPort, GeradorPdfPort geradorPdfPort,
                                      ArmazenamentoArquivoPort armazenamentoArquivoPort, Clock clock,
                                      ContratoDTOMapper contratoDTOMapper) {
        this.contratoRepositoryPort = contratoRepositoryPort;
        this.clienteRepositoryPort = clienteRepositoryPort;
        this.tenantRepositoryPort = tenantRepositoryPort;
        this.geradorPdfPort = geradorPdfPort;
        this.armazenamentoArquivoPort = armazenamentoArquivoPort;
        this.clock = clock;
        this.contratoDTOMapper = contratoDTOMapper;
    }

    @Override
    public ContratoDTO gerar(Long contratoId, Long tenantId) {
        Contrato contrato = buscarContrato(contratoId, tenantId);
        Cliente cliente = clienteRepositoryPort.buscarPorId(contrato.getClienteId(), tenantId)
                .orElseThrow(() -> new RegraNegocioException("Cliente não encontrado."));
        Tenant tenant = tenantRepositoryPort.buscarPorId(tenantId)
                .orElseThrow(() -> new RegraNegocioException("Empresa não encontrada."));

        // 1. Regras: se alguma falhar, nada muda e o contrato continua como estava
        tenant.validarAtivo();
        cliente.validarParaContrato(clock);

        // 2. Marca como "gerando" e salva (só PENDENTE ou ERRO podem ser gerados)
        contrato.iniciarGeracao();
        contratoRepositoryPort.salvar(contrato);

        // 3. Gera, guarda e conclui. Qualquer falha aqui deixa o contrato em ERRO, para tentar de novo
        try {
            byte[] pdf = geradorPdfPort.gerar(contrato, cliente, tenant);
            String chave = "tenants/%d/contratos/%d.pdf".formatted(tenantId, contrato.getId());
            armazenamentoArquivoPort.salvar(chave, pdf, "application/pdf");
            contrato.concluirGeracao(chave, Hash.sha256(pdf));
        } catch (Exception e) {
            log.error("Falha ao gerar o contrato {}", contrato.getId(), e);    // só o id no log (LGPD)
            contrato.registrarErro("Não foi possível gerar o PDF. Tente novamente.");
        }
        ContratoDTO contratoDTO = contratoDTOMapper.toDto(contratoRepositoryPort.salvar(contrato));
        contratoDTO.setClienteNome(cliente.getNomeCompleto());
        return contratoDTO;
    }

    @Override
    public LinkDownloadDTO baixar(Long contratoId, VersaoPdf versao, Long tenantId) {
        Contrato contrato = buscarContrato(contratoId, tenantId);

        if (contrato.getStatus() != StatusContrato.GERADO && contrato.getStatus() != StatusContrato.ASSINADO) {
            throw new RegraNegocioException("O PDF deste contrato ainda não está disponível");
        }
        String chave = (versao == VersaoPdf.ASSINADO) ? contrato.getChavePdfAssinado() : contrato.getChavePdf();
        if (chave == null) {
            throw new RegraNegocioException("Este contrato não tem um PDF assinado");
        }
        String url = armazenamentoArquivoPort.gerarLinkTemporario(chave, VALIDADE_DO_LINK);
        return new LinkDownloadDTO(url, LocalDateTime.now(clock).plus(VALIDADE_DO_LINK));
    }

    private Contrato buscarContrato(Long contratoId, Long tenantId) {
        return contratoRepositoryPort.buscarPorId(contratoId, tenantId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Contrato não encontrado."));
    }
}
