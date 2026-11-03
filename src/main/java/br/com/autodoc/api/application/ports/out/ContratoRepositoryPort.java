package br.com.autodoc.api.application.ports.out;

import br.com.autodoc.api.application.domain.Contrato;
import br.com.autodoc.api.application.domain.Pagina;
import br.com.autodoc.api.application.domain.StatusContrato;

import java.util.Optional;

public interface ContratoRepositoryPort {

    Contrato salvar(Contrato contrato);
    Optional<Contrato> buscarPorId(Long id, Long tenantId);
    Pagina<Contrato> listar(Long tenantId, StatusContrato status, int pagina, int tamanho);

}
