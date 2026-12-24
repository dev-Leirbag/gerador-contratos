package br.com.autodoc.api.adapters.in.service;

import br.com.autodoc.api.adapters.in.web.dto.ClienteDTO;
import br.com.autodoc.api.application.domain.Pagina;

public interface ClienteService {

    ClienteDTO cadastrar(ClienteDTO cliente, Long tenantId);
    ClienteDTO buscarPorId(Long id, Long tenantId);
    Pagina<ClienteDTO> listar(Long tenantId, Integer pagina, Integer tamanho);
    ClienteDTO atualizar(Long id, ClienteDTO cliente, Long tenantId);
    ClienteDTO conferirNomeMae(Long id, String nomeMae, Long tenantId);
}
