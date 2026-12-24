package br.com.autodoc.api.application.service;

import br.com.autodoc.api.adapters.in.service.DocumentoService;
import br.com.autodoc.api.adapters.in.web.dto.ClienteDTO;
import br.com.autodoc.api.adapters.in.web.dto.DadosExtraidosDTO;
import br.com.autodoc.api.adapters.in.web.mapper.ClienteDTOMapper;
import br.com.autodoc.api.application.domain.CampoExtraido;
import br.com.autodoc.api.application.domain.Cliente;
import br.com.autodoc.api.application.domain.DadosExtraidos;
import br.com.autodoc.api.application.domain.Tenant;
import br.com.autodoc.api.application.domain.TipoDocumento;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.domain.exceptions.RevisaoNecessariaException;
import br.com.autodoc.api.application.ports.out.ClienteRepositoryPort;
import br.com.autodoc.api.application.ports.out.ExtracaoDocumentoPort;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;

import java.time.LocalDate;
import java.util.List;

/**
 * Lê o documento (frente e, se tiver, verso). O extrair só devolve os dados para o usuário conferir; o
 * cadastrarAPartirDoDocumento já cadastra o cliente, quando dá para confiar na leitura.
 * As imagens nunca são salvas: só existem durante a requisição (LGPD).
 */
public class DocumentoServiceImpl implements DocumentoService {

    private final ExtracaoDocumentoPort extracaoDocumentoPort;
    private final LimiteDeExtracoes limiteDeExtracoes;
    private final ClienteRepositoryPort clienteRepositoryPort;
    private final TenantRepositoryPort tenantRepositoryPort;
    private final ClienteDTOMapper clienteDTOMapper;

    public DocumentoServiceImpl(ExtracaoDocumentoPort extracaoDocumentoPort, LimiteDeExtracoes limiteDeExtracoes,
                                ClienteRepositoryPort clienteRepositoryPort, TenantRepositoryPort tenantRepositoryPort,
                                ClienteDTOMapper clienteDTOMapper) {
        this.extracaoDocumentoPort = extracaoDocumentoPort;
        this.limiteDeExtracoes = limiteDeExtracoes;
        this.clienteRepositoryPort = clienteRepositoryPort;
        this.tenantRepositoryPort = tenantRepositoryPort;
        this.clienteDTOMapper = clienteDTOMapper;
    }

    @Override
    public DadosExtraidosDTO extrair(byte[] frente, byte[] verso, TipoDocumento tipoDocumento, Long tenantId) {
        return DadosExtraidosDTO.de(ler(frente, verso, tipoDocumento, tenantId));
    }

    @Override
    public ClienteDTO cadastrarAPartirDoDocumento(byte[] frente, byte[] verso, TipoDocumento tipoDocumento, Long tenantId) {
        validarEmpresaAtiva(tenantId);      // antes do OCR, para não gastar crédito à toa

        DadosExtraidos dados = ler(frente, verso, tipoDocumento, tenantId);
        List<String> camposParaRevisar = dados.camposParaRevisarNoCadastroAutomatico(tipoDocumento);
        if (!camposParaRevisar.isEmpty()) {
            throw new RevisaoNecessariaException(dados, camposParaRevisar);
        }

        Cliente cliente = montarCliente(dados, tenantId);
        if (clienteRepositoryPort.existeCpf(cliente.getCpf(), tenantId)) {
            throw new RegraNegocioException("Já existe um cliente cadastrado com o CPF informado.");
        }
        return clienteDTOMapper.toDto(clienteRepositoryPort.salvar(cliente));
    }

    private Cliente montarCliente(DadosExtraidos dados, Long tenantId) {
        Cliente cliente = new Cliente();
        cliente.setNomeCompleto(dados.nomeCompleto().valor());
        cliente.setCpf(dados.cpf().valor());
        cliente.setRg(dados.rg().valor());
        cliente.setOrgaoEmissor(dados.orgaoEmissor().valor());
        cliente.setDataNascimento(data(dados.dataNascimento()));
        cliente.setDataEmissao(data(dados.dataEmissao()));
        cliente.setDataValidade(data(dados.dataValidade()));
        cliente.setNomeMae(dados.nomeMae().valor());
        cliente.setNomeMaeConferido(false);     // o OCR erra esse campo: sem a conferência, não tem contrato
        cliente.setNaturalidade(dados.naturalidade().valor());
        cliente.setTenantId(tenantId);
        return cliente;
    }

    // O OCR entrega as datas como texto, no formato 2002-09-17. No RG, a validade vem vazia
    private LocalDate data(CampoExtraido campo) {
        return campo.valor() == null ? null : LocalDate.parse(campo.valor());
    }

    private void validarEmpresaAtiva(Long tenantId) {
        Tenant tenant = tenantRepositoryPort.buscarPorId(tenantId)
                .orElseThrow(() -> new RegraNegocioException("Empresa não encontrada."));
        tenant.validarAtivo();
    }

    private DadosExtraidos ler(byte[] frente, byte[] verso, TipoDocumento tipoDocumento, Long tenantId) {
        // 1º: validar os arquivos (de graça, antes de gastar crédito)
        ValidadorDeArquivo.validar(frente);
        if (verso != null) ValidadorDeArquivo.validar(verso);

        // 2º: o limite por empresa (cada lado é uma leitura paga no Textract)
        limiteDeExtracoes.registrarUso(tenantId, verso == null ? 1 : 2);

        // 3º: o OCR, um lado de cada vez, e a junção pela maior confiança
        DadosExtraidos dados = extracaoDocumentoPort.extrair(frente, tipoDocumento);
        if (verso != null) {
            dados = dados.combinar(extracaoDocumentoPort.extrair(verso, tipoDocumento));
        }
        return dados;
    }
}
