package br.com.autodoc.api.application.service;

import br.com.autodoc.api.adapters.in.service.ContratoService;
import br.com.autodoc.api.adapters.in.web.dto.ContratoDTO;
import br.com.autodoc.api.adapters.in.web.mapper.ContratoDTOMapper;
import br.com.autodoc.api.application.domain.*;
import br.com.autodoc.api.application.domain.exceptions.RecursoNaoEncontradoException;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.ArmazenamentoArquivoPort;
import br.com.autodoc.api.application.ports.out.ClienteRepositoryPort;
import br.com.autodoc.api.application.ports.out.ContratoRepositoryPort;
import br.com.autodoc.api.application.ports.out.GeradorPdfPort;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;
import br.com.autodoc.api.application.ports.out.UsuarioRepositoryPort;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public class ContratoServiceImpl implements ContratoService {

    private final ContratoRepositoryPort contratoRepositoryPort;
    private final ClienteRepositoryPort clienteRepositoryPort;
    private final TenantRepositoryPort tenantRepositoryPort;
    private final UsuarioRepositoryPort usuarioRepositoryPort;
    private final GeradorPdfPort geradorPdfPort;
    private final ArmazenamentoArquivoPort armazenamentoArquivoPort;
    private final Clock clock;
    private final ContratoDTOMapper contratoDTOMapper;

    public ContratoServiceImpl(ContratoRepositoryPort contratoRepositoryPort, ClienteRepositoryPort clienteRepositoryPort, TenantRepositoryPort tenantRepositoryPort, UsuarioRepositoryPort usuarioRepositoryPort, GeradorPdfPort geradorPdfPort, ArmazenamentoArquivoPort armazenamentoArquivoPort, Clock clock, ContratoDTOMapper contratoDTOMapper) {
        this.contratoRepositoryPort = contratoRepositoryPort;
        this.clienteRepositoryPort = clienteRepositoryPort;
        this.tenantRepositoryPort = tenantRepositoryPort;
        this.usuarioRepositoryPort = usuarioRepositoryPort;
        this.geradorPdfPort = geradorPdfPort;
        this.armazenamentoArquivoPort = armazenamentoArquivoPort;
        this.clock = clock;
        this.contratoDTOMapper = contratoDTOMapper;
    }

    @Override
    public ContratoDTO criar(ContratoDTO contrato, Long tenantId) {

        validaEmpresaAtiva(tenantId);
        Cliente cliente = buscarClienteParaContrato(contrato.getClienteId(), tenantId);
        validarTipoContrato(contrato.getTipoContrato());

        Contrato contratoDomain = Contrato.novo(contrato.getTipoContrato(), contrato.getClienteId(), tenantId);
        contratoDomain = contratoRepositoryPort.salvar(contratoDomain);

        return paraDto(contratoDomain, cliente.getNomeCompleto(), null);   // acabou de nascer: ninguém assinou
    }


    @Override
    public ContratoDTO buscarPorId(Long id, Long tenantId) {
        return comNomes(buscarDominio(id, tenantId), tenantId);
    }

    @Override
    public Pagina<ContratoDTO> listar(Long tenantId, StatusContrato statusContrato, Integer pagina, Integer tamanho) {
        Pagina<Contrato> resultado = contratoRepositoryPort.listar(tenantId, statusContrato, pagina, tamanho);

        // Uma consulta só para os clientes de todos os contratos da página (e não uma por contrato)
        Set<Long> idsDosClientes = resultado.itens().stream().map(Contrato::getClienteId).collect(Collectors.toSet());
        Map<Long, String> nomes = clienteRepositoryPort.buscarPorIds(idsDosClientes, tenantId).stream()
                .collect(Collectors.toMap(Cliente::getId, Cliente::getNomeCompleto));
        Map<Long, String> nomesDeQuemAssinou = buscarNomesDeQuemAssinou(resultado.itens(), tenantId);

        return new Pagina<>(
                resultado
                        .itens()
                        .stream()
                        .map(contrato -> paraDto(contrato, nomes.get(contrato.getClienteId()),
                                nomesDeQuemAssinou.get(contrato.getAssinadoPor())))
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

        return comNomes(contrato, tenantId);
    }

    @Override
    public ContratoDTO assinar(Long id, byte[] pdfAssinado, Long usuarioId, Long tenantId) {

        validaEmpresaAtiva(tenantId);
        Contrato contrato = buscarDominio(id, tenantId);

        // Tudo é conferido ANTES de guardar: um envio recusado não pode trocar o PDF assinado que já existe
        contrato.validarParaAssinatura();
        ValidadorDeArquivo.validarPdfAssinado(pdfAssinado);

        String chave = "tenants/%d/contratos/%d-assinado.pdf".formatted(tenantId, contrato.getId());
        armazenamentoArquivoPort.salvar(chave, pdfAssinado, "application/pdf");
        contrato.marcarComoAssinado(chave, Hash.sha256(pdfAssinado), usuarioId, LocalDateTime.now(clock));
        contrato = contratoRepositoryPort.salvar(contrato);

        return comNomes(contrato, tenantId);

    }

    @Override
    public List<String> tiposDisponiveis() {
        return geradorPdfPort.tiposDisponiveis();
    }

    // Para um contrato só: busca o cliente e quem assinou. Na listagem, eles são buscados todos de uma vez
    private ContratoDTO comNomes(Contrato contrato, Long tenantId) {
        String nome = clienteRepositoryPort.buscarPorId(contrato.getClienteId(), tenantId)
                .map(Cliente::getNomeCompleto)
                .orElse(null);
        String assinadoPor = buscarNomesDeQuemAssinou(List.of(contrato), tenantId).get(contrato.getAssinadoPor());
        return paraDto(contrato, nome, assinadoPor);
    }

    // Os nomes pelo id do usuário. Sem nenhum contrato assinado, nem consulta o banco
    private Map<Long, String> buscarNomesDeQuemAssinou(List<Contrato> contratos, Long tenantId) {
        Set<Long> idsDosUsuarios = contratos.stream()
                .map(Contrato::getAssinadoPor)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (idsDosUsuarios.isEmpty()) {
            return new HashMap<>();     // o Map.of() não aceita o get(null) de um contrato sem assinatura
        }
        return usuarioRepositoryPort.buscarPorIds(idsDosUsuarios, tenantId).stream()
                .collect(Collectors.toMap(Usuario::getId, Usuario::getNome));
    }

    private ContratoDTO paraDto(Contrato contrato, String clienteNome, String assinadoPor) {
        ContratoDTO contratoDTO = contratoDTOMapper.toDto(contrato);
        contratoDTO.setClienteNome(clienteNome);
        contratoDTO.setAssinadoPor(assinadoPor);
        return contratoDTO;
    }

    private void validaEmpresaAtiva(Long tenantId) {
        Tenant tenant = tenantRepositoryPort.buscarPorId(tenantId)
                .orElseThrow(() -> new RegraNegocioException("Empresa não encontrada"));
        tenant.validarAtivo();
    }

    private Cliente buscarClienteParaContrato(Long clienteId, Long tenantId) {
        Cliente cliente = clienteRepositoryPort.buscarPorId(clienteId, tenantId)
                .orElseThrow(() -> new RegraNegocioException("Cliente não encontrado."));

        cliente.validarParaContrato(clock);
        return cliente;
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
