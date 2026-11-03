package br.com.autodoc.api.application.ports.out;

import br.com.autodoc.api.application.domain.Cliente;
import br.com.autodoc.api.application.domain.Pagina;

import java.util.Optional;

public interface ClienteRepositoryPort {
    Cliente salvar(Cliente cliente);
    Optional<Cliente> buscarPorId(Long id, Long tenantId);
    Optional<Cliente> buscarPorCpf(String cpf, Long tenantId);
    boolean existeCpf(String cpf, Long tenantId);
    Pagina<Cliente> listar(Long tenantId, int pagina, int tamanho);
}
