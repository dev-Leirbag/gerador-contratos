package br.com.autodoc.api.adapters.out.persistence.service;

import java.util.Collection;
import java.util.List;
import br.com.autodoc.api.adapters.out.persistence.entity.UsuarioEntity;
import br.com.autodoc.api.adapters.out.persistence.mapper.UsuarioEntityMapper;
import br.com.autodoc.api.adapters.out.persistence.repository.UsuarioJpaRepository;
import br.com.autodoc.api.application.domain.Pagina;
import br.com.autodoc.api.application.domain.Usuario;
import br.com.autodoc.api.application.ports.out.UsuarioRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class UsuarioPersistenceAdapter implements UsuarioRepositoryPort {

    private final UsuarioJpaRepository usuarioJpaRepository;
    private final UsuarioEntityMapper usuarioEntityMapper;

    @Override
    public Usuario salvar(Usuario usuario) {
        UsuarioEntity usuarioEntity = usuarioJpaRepository.save(usuarioEntityMapper.toEntity(usuario));
        return usuarioEntityMapper.toDomain(usuarioEntity);
    }

    @Override
    public Optional<Usuario> buscarPorEmail(String email) {
        return usuarioJpaRepository.findByEmail(email)
                .map(usuarioEntityMapper::toDomain);
    }

    @Override
    public Optional<Usuario> buscarPorId(Long id) {
        return usuarioJpaRepository.findById(id)
                .map(usuarioEntityMapper::toDomain);
    }

    @Override
    public List<Usuario> buscarPorIds(Collection<Long> ids, Long tenantId) {
        return usuarioJpaRepository.findAllByIdInAndTenantId(ids, tenantId)
                .stream()
                .map(usuarioEntityMapper::toDomain)
                .toList();
    }

    @Override
    public boolean existeEmail(String email) {
        return usuarioJpaRepository.existsByEmail(email);
    }

    @Override
    public Pagina<Usuario> listar(Long tenantId, int pagina, int tamanho) {
        Page<UsuarioEntity> page = usuarioJpaRepository.findAllByTenantId(
                tenantId,
                PageRequest.of(pagina, tamanho, Sort.by("nome")));

        return new Pagina<>(
                page.map(usuarioEntityMapper::toDomain).getContent(), pagina, tamanho, page.getTotalElements()
        );
    }
}
