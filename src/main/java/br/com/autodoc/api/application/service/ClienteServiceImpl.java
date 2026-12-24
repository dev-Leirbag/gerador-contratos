package br.com.autodoc.api.application.service;

import br.com.autodoc.api.adapters.in.service.ClienteService;
import br.com.autodoc.api.adapters.in.web.dto.ClienteDTO;
import br.com.autodoc.api.adapters.in.web.mapper.ClienteDTOMapper;
import br.com.autodoc.api.application.domain.Cliente;
import br.com.autodoc.api.application.domain.Pagina;
import br.com.autodoc.api.application.domain.Tenant;
import br.com.autodoc.api.application.domain.exceptions.RecursoNaoEncontradoException;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.ClienteRepositoryPort;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;

import java.util.Objects;

public class ClienteServiceImpl implements ClienteService {

    private final ClienteRepositoryPort clienteRepositoryPort;
    private final TenantRepositoryPort tenantRepositoryPort;
    private final ClienteDTOMapper clienteDTOMapper;

    public ClienteServiceImpl(ClienteRepositoryPort clienteRepositoryPort, TenantRepositoryPort tenantRepositoryPort, ClienteDTOMapper clienteDTOMapper) {
        this.clienteRepositoryPort = clienteRepositoryPort;
        this.tenantRepositoryPort = tenantRepositoryPort;
        this.clienteDTOMapper = clienteDTOMapper;
    }

    @Override
    public ClienteDTO cadastrar(ClienteDTO cliente, Long tenantId) {

        validarEmpresaAtiva(tenantId);

        Cliente clienteDomain = clienteDTOMapper.toDomain(cliente);

        if(clienteRepositoryPort.existeCpf(clienteDomain.getCpf(), tenantId)){
            throw new RegraNegocioException("Já existe um cliente cadastrado com o CPF informado.");
        }

        clienteDomain.setTenantId(tenantId);
        Cliente clienteSalvo = clienteRepositoryPort.salvar(clienteDomain);
        return clienteDTOMapper.toDto(clienteSalvo);
    }

    @Override
    public ClienteDTO buscarPorId(Long id, Long tenantId) {
        return clienteDTOMapper.toDto(buscarDominio(id, tenantId));
    }

    @Override
    public Pagina<ClienteDTO> listar(Long tenantId, Integer pagina, Integer tamanho) {
        Pagina<Cliente> resultado = clienteRepositoryPort.listar(tenantId, pagina, tamanho);

        return new Pagina<>(
                resultado
                        .itens()
                        .stream()
                        .map(clienteDTOMapper::toDto)
                        .toList(),
                resultado.pagina(),
                resultado.tamanho(),
                resultado.total()
        );
    }

    @Override
    public ClienteDTO atualizar(Long id, ClienteDTO cliente, Long tenantId) {
        validarEmpresaAtiva(tenantId);

        Cliente clienteAtual = buscarDominio(id, tenantId);
        Cliente clienteNovo = clienteDTOMapper.toDomain(cliente);

        boolean cpfMudou = !clienteAtual.getCpf().equals(clienteNovo.getCpf());
        if (cpfMudou && clienteRepositoryPort.existeCpf(clienteNovo.getCpf(), tenantId)) {
            throw new RegraNegocioException("Já existe um cliente cadastrado com o CPF informado.");
        }

        clienteNovo.setId(id);
        clienteNovo.setTenantId(tenantId);
        // Editar outro campo não vale como conferência. Trocar o nome da mãe vale: uma pessoa acabou de digitá-lo
        boolean nomeMaeMudou = !Objects.equals(clienteAtual.getNomeMae(), clienteNovo.getNomeMae());
        clienteNovo.setNomeMaeConferido(clienteAtual.isNomeMaeConferido() || nomeMaeMudou);
        Cliente clienteAtualizado = clienteRepositoryPort.salvar(clienteNovo);
        return clienteDTOMapper.toDto(clienteAtualizado);
    }

    @Override
    public ClienteDTO conferirNomeMae(Long id, String nomeMae, Long tenantId) {
        validarEmpresaAtiva(tenantId);

        Cliente cliente = buscarDominio(id, tenantId);
        cliente.conferirNomeMae(nomeMae);
        return clienteDTOMapper.toDto(clienteRepositoryPort.salvar(cliente));
    }

    private Cliente buscarDominio(Long id, Long tenantId){
        return clienteRepositoryPort.buscarPorId(id, tenantId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente não encontrado."));
    }


    private void validarEmpresaAtiva(Long tenantId){
        Tenant tenant = tenantRepositoryPort.buscarPorId(tenantId)
                .orElseThrow(() -> new RegraNegocioException("Empresa não encontrada."));
        tenant.validarAtivo();
    }
}
