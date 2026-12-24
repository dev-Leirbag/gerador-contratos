package br.com.autodoc.api.adapters.out.persistence.service;

import br.com.autodoc.api.adapters.out.persistence.entity.ClienteEntity;
import br.com.autodoc.api.adapters.out.persistence.mapper.ClienteEntityMapper;
import br.com.autodoc.api.adapters.out.persistence.repository.ClienteJpaRepository;
import br.com.autodoc.api.application.domain.Cliente;
import br.com.autodoc.api.application.domain.Pagina;
import br.com.autodoc.api.application.ports.out.ClienteRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ClientePersistenceAdapter implements ClienteRepositoryPort {

    private final ClienteJpaRepository clienteJpaRepository;
    private final ClienteEntityMapper clienteEntityMapper;

    @Override
    public Cliente salvar(Cliente cliente) {
        ClienteEntity clienteEntity = clienteJpaRepository.save(clienteEntityMapper.toEntity(cliente));
        return clienteEntityMapper.toDomain(clienteEntity);
    }

    @Override
    public Optional<Cliente> buscarPorId(Long id, Long tenantId) {
        return clienteJpaRepository.findByIdAndTenantId(id, tenantId)
                .map(clienteEntityMapper::toDomain);
    }

    @Override
    public List<Cliente> buscarPorIds(Collection<Long> ids, Long tenantId) {
        return clienteJpaRepository.findAllByIdInAndTenantId(ids, tenantId)
                .stream()
                .map(clienteEntityMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<Cliente> buscarPorCpf(String cpf, Long tenantId) {
        return clienteJpaRepository.findByCpfAndTenantId(cpf, tenantId)
                .map(clienteEntityMapper::toDomain);
    }

    @Override
    public boolean existeCpf(String cpf, Long tenantId) {
        return clienteJpaRepository.existsByCpfAndTenantId(cpf, tenantId);
    }

    @Override
    public Pagina<Cliente> listar(Long tenantId, int pagina, int tamanho) {
        Page<ClienteEntity> page = clienteJpaRepository.findAllByTenantId(
                tenantId,
                PageRequest.of(pagina, tamanho, Sort.by("nomeCompleto")));

        return new Pagina<>(
                page.map(clienteEntityMapper::toDomain).getContent(), pagina, tamanho, page.getTotalElements()
        );
    }
}
