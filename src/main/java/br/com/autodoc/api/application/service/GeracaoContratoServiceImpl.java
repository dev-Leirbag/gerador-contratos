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
import br.com.autodoc.api.application.ports.out.FilaDeGeracaoPort;
import br.com.autodoc.api.application.ports.out.GeradorPdfPort;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

public class GeracaoContratoServiceImpl implements GeracaoContratoService {

    // SLF4J é só uma interface de log (não é Spring), então pode ser usada no núcleo
    private static final Logger log = LoggerFactory.getLogger(GeracaoContratoServiceImpl.class);
    private static final Duration VALIDADE_DO_LINK = Duration.ofMinutes(10);
    private static final String ERRO_AO_GERAR = "Não foi possível gerar o PDF. Tente novamente.";
    private static final String ERRO_AO_ENFILEIRAR = "Não foi possível enfileirar a geração do PDF. Tente novamente.";

    private final ContratoRepositoryPort contratoRepositoryPort;
    private final ClienteRepositoryPort clienteRepositoryPort;
    private final TenantRepositoryPort tenantRepositoryPort;
    private final GeradorPdfPort geradorPdfPort;
    private final ArmazenamentoArquivoPort armazenamentoArquivoPort;
    private final FilaDeGeracaoPort filaDeGeracaoPort;
    private final Clock clock;
    private final ContratoDTOMapper contratoDTOMapper;

    public GeracaoContratoServiceImpl(ContratoRepositoryPort contratoRepositoryPort, ClienteRepositoryPort clienteRepositoryPort,
                                      TenantRepositoryPort tenantRepositoryPort, GeradorPdfPort geradorPdfPort,
                                      ArmazenamentoArquivoPort armazenamentoArquivoPort, FilaDeGeracaoPort filaDeGeracaoPort, Clock clock,
                                      ContratoDTOMapper contratoDTOMapper) {
        this.contratoRepositoryPort = contratoRepositoryPort;
        this.clienteRepositoryPort = clienteRepositoryPort;
        this.tenantRepositoryPort = tenantRepositoryPort;
        this.geradorPdfPort = geradorPdfPort;
        this.armazenamentoArquivoPort = armazenamentoArquivoPort;
        this.filaDeGeracaoPort = filaDeGeracaoPort;
        this.clock = clock;
        this.contratoDTOMapper = contratoDTOMapper;
    }

    @Override
    public ContratoDTO gerar(Long contratoId, Long tenantId) {
        Contrato contrato = buscarContrato(contratoId, tenantId);
        Cliente cliente = buscarCliente(contrato, tenantId);
        Tenant tenant = buscarTenant(tenantId);

        // 1. Regras: se alguma falhar, nada muda e o contrato continua como estava
        tenant.validarAtivo();
        cliente.validarParaContrato(clock);

        // 2. Marca como "gerando" e salva (só PENDENTE ou ERRO podem ser gerados).
        //    Tem que ser antes de publicar: o consumidor pode receber a mensagem no mesmo instante
        contrato.iniciarGeracao();
        contrato = contratoRepositoryPort.salvar(contrato);

        // 3. Põe na fila. O PDF é gerado depois, pelo processar
        try {
            filaDeGeracaoPort.publicar(contratoId, tenantId);
        } catch (RuntimeException e) {
            log.error("Falha ao enfileirar o contrato {}", contratoId, e);
            contrato = registrarErroSeEstiverGerando(contratoId, tenantId, ERRO_AO_ENFILEIRAR).orElse(contrato);
        }
        ContratoDTO contratoDTO = contratoDTOMapper.toDto(contrato);
        contratoDTO.setClienteNome(cliente.getNomeCompleto());
        return contratoDTO;
    }

    @Override
    public void processar(Long contratoId, Long tenantId) {
        Contrato contrato = buscarContrato(contratoId, tenantId);

        // A fila pode entregar a mesma mensagem duas vezes: quem não está mais GERANDO já foi resolvido
        if (contrato.getStatus() != StatusContrato.GERANDO) {
            log.info("Contrato {} já está {}: mensagem ignorada", contratoId, contrato.getStatus());
            return;
        }
        Cliente cliente = buscarCliente(contrato, tenantId);
        Tenant tenant = buscarTenant(tenantId);

        // Uma falha no PDF ou no armazenamento deixa o contrato em ERRO, para o usuário tentar de novo.
        // Uma falha no banco (as buscas acima e o salvar abaixo) sai daqui como exceção, e a fila tenta de novo
        try {
            byte[] pdf = geradorPdfPort.gerar(contrato, cliente, tenant);
            String chave = "tenants/%d/contratos/%d.pdf".formatted(tenantId, contratoId);
            armazenamentoArquivoPort.salvar(chave, pdf, "application/pdf");
            contrato.concluirGeracao(chave, Hash.sha256(pdf));
        } catch (Exception e) {
            log.error("Falha ao gerar o contrato {}", contratoId, e);    // só o id no log (LGPD)
            contrato.registrarErro(ERRO_AO_GERAR);
        }
        contratoRepositoryPort.salvar(contrato);
    }

    @Override
    public void registrarFalha(Long contratoId, Long tenantId) {
        registrarErroSeEstiverGerando(contratoId, tenantId, ERRO_AO_GERAR);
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

    // Lê o contrato de novo antes de marcar o erro: a mensagem pode ter chegado ao consumidor mesmo com a falha
    // (a confirmação se perdeu, por exemplo), e um contrato já GERADO não pode voltar para ERRO
    private Optional<Contrato> registrarErroSeEstiverGerando(Long contratoId, Long tenantId, String motivo) {
        return contratoRepositoryPort.buscarPorId(contratoId, tenantId).map(contrato -> {
            if (contrato.getStatus() != StatusContrato.GERANDO) {
                return contrato;
            }
            contrato.registrarErro(motivo);
            return contratoRepositoryPort.salvar(contrato);
        });
    }

    private Cliente buscarCliente(Contrato contrato, Long tenantId) {
        return clienteRepositoryPort.buscarPorId(contrato.getClienteId(), tenantId)
                .orElseThrow(() -> new RegraNegocioException("Cliente não encontrado."));
    }

    private Tenant buscarTenant(Long tenantId) {
        return tenantRepositoryPort.buscarPorId(tenantId)
                .orElseThrow(() -> new RegraNegocioException("Empresa não encontrada."));
    }

    private Contrato buscarContrato(Long contratoId, Long tenantId) {
        return contratoRepositoryPort.buscarPorId(contratoId, tenantId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Contrato não encontrado."));
    }
}
