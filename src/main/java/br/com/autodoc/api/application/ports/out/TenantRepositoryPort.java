package br.com.autodoc.api.application.ports.out;

import br.com.autodoc.api.application.domain.Pagina;
import br.com.autodoc.api.application.domain.Tenant;

import java.util.Optional;

public interface TenantRepositoryPort {

    Tenant salvar(Tenant tenant);
    Optional<Tenant> buscarPorId(Long id);
    boolean existeCnpj(String cnpj);
    Pagina<Tenant> listar(int pagina, int tamanho);

}
