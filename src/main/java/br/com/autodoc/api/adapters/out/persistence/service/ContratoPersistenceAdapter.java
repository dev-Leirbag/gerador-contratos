package br.com.autodoc.api.adapters.out.persistence.service;

import br.com.autodoc.api.adapters.out.persistence.entity.ContratoEntity;
import br.com.autodoc.api.adapters.out.persistence.mapper.ContratoEntityMapper;
import br.com.autodoc.api.adapters.out.persistence.repository.ContratoJpaRepository;
import br.com.autodoc.api.application.domain.Contrato;
import br.com.autodoc.api.application.domain.Pagina;
import br.com.autodoc.api.application.domain.StatusContrato;
import br.com.autodoc.api.application.ports.out.ContratoRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ContratoPersistenceAdapter implements ContratoRepositoryPort {

    private final ContratoJpaRepository contratoRepository;
    private final ContratoEntityMapper contratoEntityMapper;

    @Override
    public Contrato salvar(Contrato contrato) {
        ContratoEntity contratoEntity = contratoRepository.save(
                contratoEntityMapper.toEntity(contrato));

        return contratoEntityMapper.toDomain(contratoEntity);
    }

    @Override
    public Optional<Contrato> buscarPorId(Long id, Long tenantId) {
        return contratoRepository.findByIdAndTenantId(id, tenantId)
                .map(contratoEntityMapper::toDomain);
    }

    @Override
    public Pagina<Contrato> listar(Long tenantId, StatusContrato status, int pagina, int tamanho) {

        if (status == null) {
            Page<ContratoEntity> page = contratoRepository.findAllByTenantId(
                    tenantId, PageRequest.of(pagina, tamanho, Sort.by("id")));
            return new Pagina<>(
                    page.map(contratoEntityMapper::toDomain).getContent(), pagina, tamanho, page.getTotalElements()
            );
        }

        Page<ContratoEntity> page = contratoRepository.findAllByTenantIdAndStatus(
                tenantId, status, PageRequest.of(pagina, tamanho, Sort.by("id")));
        return new Pagina<>(
                page.map(contratoEntityMapper::toDomain).getContent(), pagina, tamanho, page.getTotalElements()
        );
    }
}
