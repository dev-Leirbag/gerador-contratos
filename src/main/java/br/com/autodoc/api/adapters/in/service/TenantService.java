package br.com.autodoc.api.adapters.in.service;

import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;

public interface TenantService {

    TenantDTO cadastrar(TenantDTO tenantDTO);
}
