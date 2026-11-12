package br.com.autodoc.api.application.service;

import br.com.autodoc.api.adapters.in.service.TenantService;
import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;
import br.com.autodoc.api.adapters.in.web.mapper.TenantDTOMapper;
import br.com.autodoc.api.application.domain.Tenant;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;

public class TenantServiceImpl implements TenantService {

    private final TenantRepositoryPort tenantRepositoryPort;
    private final TenantDTOMapper tenantDTOMapper;

    public TenantServiceImpl(TenantRepositoryPort tenantRepositoryPort, TenantDTOMapper tenantDTOMapper) {
        this.tenantRepositoryPort = tenantRepositoryPort;
        this.tenantDTOMapper = tenantDTOMapper;
    }

    @Override
    public TenantDTO cadastrar(TenantDTO tenantDTO) {

        validarCnpj(tenantDTO.getCnpj());

        Tenant tenant = tenantDTOMapper.toDomain(tenantDTO);
        Tenant tenantSalvo = tenantRepositoryPort.salvar(tenant);

        return tenantDTOMapper.toDto(tenantSalvo);
    }

    private void validarCnpj(String cnpj) {
        if(tenantRepositoryPort.existeCnpj(cnpj)){
            throw new RegraNegocioException("Já existe um CNPJ cadastrado");
        }
    }
}
