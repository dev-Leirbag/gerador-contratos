package br.com.autodoc.api.application.service;

import br.com.autodoc.api.adapters.in.service.ContratoService;
import br.com.autodoc.api.adapters.in.web.dto.ContratoDTO;
import br.com.autodoc.api.adapters.in.web.mapper.ContratoDTOMapper;
import br.com.autodoc.api.application.domain.*;
import br.com.autodoc.api.application.domain.exceptions.RecursoNaoEncontradoException;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.ClienteRepositoryPort;
import br.com.autodoc.api.application.ports.out.ContratoRepositoryPort;
import br.com.autodoc.api.application.ports.out.GeradorPdfPort;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;

import java.time.Clock;

public class ContratoServiceImpl implements ContratoService {

    private final ContratoRepositoryPort contratoRepositoryPort;
    private final ClienteRepositoryPort clienteRepositoryPort;
    private final TenantRepositoryPort tenantRepositoryPort;
    private final GeradorPdfPort geradorPdfPort;
    private final Clock clock;
    private final ContratoDTOMapper contratoDTOMapper;

    public ContratoServiceImpl(ContratoRepositoryPort contratoRepositoryPort, ClienteRepositoryPort clienteRepositoryPort, TenantRepositoryPort tenantRepositoryPort, GeradorPdfPort geradorPdfPort, Clock clock, ContratoDTOMapper contratoDTOMapper) {
        this.contratoRepositoryPort = contratoRepositoryPort;
        this.clienteRepositoryPort = clienteRepositoryPort;
        this.tenantRepositoryPort = tenantRepositoryPort;
        this.geradorPdfPort = geradorPdfPort;
        this.clock = clock;
        this.contratoDTOMapper = contratoDTOMapper;
    }

    @Override
    public ContratoDTO criar(ContratoDTO contrato, Long tenantId) {

        validaEmpresaAtiva(tenantId);
        validarClienteParaContrato(contrato.getClienteId(), tenantId);
        validarTipoContrato(contrato.getTipoContrato());

        Contrato contratoDomain = Contrato.novo(contrato.getTipoContrato(), contrato.getClienteId(), tenantId);
        contratoDomain = contratoRepositoryPort.salvar(contratoDomain);

        return contratoDTOMapper.toDto(contratoDomain);
    }


    @Override
    public ContratoDTO buscarPorId(Long id, Long tenantId) {
        return contratoDTOMapper.toDto(buscarDominio(id, tenantId));
    }

    @Override
    public Pagina<ContratoDTO> listar(Long tenantId, StatusContrato statusContrato, Integer pagina, Integer tamanho) {
        Pagina<Contrato> resultado = contratoRepositoryPort.listar(tenantId, statusContrato, pagina, tamanho);

        return new Pagina<>(
                resultado
                        .itens()
                        .stream()
                        .map(contratoDTOMapper::toDto)
                        .toList(),
                resultado.pagina(),
                resultado.tamanho(),
                resultado.total()
        );
    }

    @Override
    public ContratoDTO cancelar(Long id, Long tenantId) {

        validaEmpresaAtiva(tenantId);
        Contrato contrato = buscarDominio(id, tenantId);
        contrato.cancelar();
        contrato = contratoRepositoryPort.salvar(contrato);

        return contratoDTOMapper.toDto(contrato);
    }

    @Override
    public ContratoDTO assinar(Long id, Long tenantId) {

        validaEmpresaAtiva(tenantId);
        Contrato contrato = buscarDominio(id, tenantId);
        contrato.marcarComoAssinado();
        contrato = contratoRepositoryPort.salvar(contrato);

        return contratoDTOMapper.toDto(contrato);

    }

    private void validaEmpresaAtiva(Long tenantId) {
        Tenant tenant = tenantRepositoryPort.buscarPorId(tenantId)
                .orElseThrow(() -> new RegraNegocioException("Empresa não encontrada"));
        tenant.validarAtivo();
    }

    private void validarClienteParaContrato(Long clienteId, Long tenantId) {
        Cliente cliente = clienteRepositoryPort.buscarPorId(clienteId, tenantId)
                .orElseThrow(() -> new RegraNegocioException("Cliente não encontrado."));

        cliente.validarParaContrato(clock);
    }

    // Sem um modelo .jrxml para o tipo, o contrato nunca conseguiria ser gerado: melhor recusar já na criação
    private void validarTipoContrato(String tipoContrato) {
        if (!geradorPdfPort.temModelo(tipoContrato)) {
            throw new RegraNegocioException("Não existe modelo para o tipo de contrato " + tipoContrato);
        }
    }

    private Contrato buscarDominio(Long id, Long tenantId) {
        return contratoRepositoryPort.buscarPorId(id, tenantId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Contrato não encontrado."));
    }


}
