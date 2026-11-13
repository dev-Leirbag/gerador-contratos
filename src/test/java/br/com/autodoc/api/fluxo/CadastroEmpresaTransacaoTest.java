package br.com.autodoc.api.fluxo;

import br.com.autodoc.api.TesteIntegracaoBase;
import br.com.autodoc.api.adapters.in.service.TenantService;
import br.com.autodoc.api.adapters.in.web.dto.AdministradorDTO;
import br.com.autodoc.api.adapters.in.web.dto.CadastroEmpresaDTO;
import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;
import br.com.autodoc.api.application.ports.out.UsuarioRepositoryPort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * A empresa e o primeiro admin são criados numa transação só. Para provar, o salvar do usuário falha
 * DEPOIS de a empresa ter sido salva: a empresa tem que sumir junto.
 *
 * Esta classe NÃO é @Transactional de propósito: com a transação do teste por fora, a do service
 * entraria nela, e não daria para ver o desfazer acontecendo.
 */
class CadastroEmpresaTransacaoTest extends TesteIntegracaoBase {

    @MockitoBean
    UsuarioRepositoryPort usuarioRepositoryPort;     // só nesta classe: o salvar do usuário falha

    @Autowired
    TenantService tenantService;

    @Autowired
    TenantRepositoryPort tenantRepositoryPort;

    @Test
    void seOAdminNaoForSalvoAEmpresaTambemNaoFica() {
        when(usuarioRepositoryPort.salvar(any())).thenThrow(new IllegalStateException("o banco caiu"));

        assertThrows(IllegalStateException.class, () -> tenantService.cadastrarComAdministrador(cadastro()));

        assertFalse(tenantRepositoryPort.existeCnpj("98765432000198"), "a empresa ficou sem o admin");
    }

    private CadastroEmpresaDTO cadastro() {
        TenantDTO empresa = new TenantDTO();
        empresa.setNomeFantasia("Empresa da Transação");
        empresa.setCnpj("98765432000198");
        empresa.setAtivo(true);
        AdministradorDTO admin = new AdministradorDTO();
        admin.setNome("Fulano");
        admin.setEmail("fulano@transacao.com");
        admin.setSenha("Senha@123");
        return new CadastroEmpresaDTO(empresa, admin);
    }
}
