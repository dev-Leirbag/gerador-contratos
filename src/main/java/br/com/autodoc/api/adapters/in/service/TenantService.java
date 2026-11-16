package br.com.autodoc.api.adapters.in.service;

import br.com.autodoc.api.adapters.in.web.dto.CadastroEmpresaDTO;
import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;
import org.springframework.transaction.annotation.Transactional;

public interface TenantService {

    TenantDTO cadastrar(TenantDTO tenantDTO);

    // A empresa e o primeiro administrador numa transação só: ou cria os dois, ou nenhum.
    // O @Transactional fica aqui na interface (que é do adapter) para o núcleo continuar sem Spring.
    @Transactional
    CadastroEmpresaDTO cadastrarComAdministrador(CadastroEmpresaDTO cadastro);
}
