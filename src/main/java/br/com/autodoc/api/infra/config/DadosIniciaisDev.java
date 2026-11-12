package br.com.autodoc.api.infra.config;

import br.com.autodoc.api.adapters.in.service.TenantService;
import br.com.autodoc.api.adapters.in.service.UsuarioService;
import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;
import br.com.autodoc.api.adapters.in.web.dto.UsuarioDTO;
import br.com.autodoc.api.application.domain.Perfil;
import br.com.autodoc.api.application.ports.out.UsuarioRepositoryPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Só no profile dev: cria uma empresa e um usuário ADMIN na subida, para ser possível fazer o primeiro login.
 * A senha vem da variável de ambiente ADMIN_SENHA_INICIAL (nunca do código).
 */
@Slf4j
@Component
@Profile("dev")
public class DadosIniciaisDev implements CommandLineRunner {

    static final String EMAIL_ADMIN = "admin@teste.com";

    private final UsuarioRepositoryPort usuarioRepositoryPort;
    private final TenantService tenantService;
    private final UsuarioService usuarioService;
    private final String senhaAdmin;

    public DadosIniciaisDev(UsuarioRepositoryPort usuarioRepositoryPort, TenantService tenantService,
                            UsuarioService usuarioService, @Value("${ADMIN_SENHA_INICIAL:}") String senhaAdmin) {
        this.usuarioRepositoryPort = usuarioRepositoryPort;
        this.tenantService = tenantService;
        this.usuarioService = usuarioService;
        this.senhaAdmin = senhaAdmin;
    }

    @Override
    public void run(String... args) {
        if (usuarioRepositoryPort.existeEmail(EMAIL_ADMIN)) {
            return;
        }
        if (senhaAdmin.isBlank()) {
            log.warn("ADMIN_SENHA_INICIAL não definida: o usuário {} não foi criado", EMAIL_ADMIN);
            return;
        }

        TenantDTO novaEmpresa = new TenantDTO();
        novaEmpresa.setNomeFantasia("Empresa Teste");
        novaEmpresa.setCnpj("11222333000181");
        novaEmpresa.setAtivo(true);
        TenantDTO empresa = tenantService.cadastrar(novaEmpresa);

        UsuarioDTO admin = new UsuarioDTO();
        admin.setNome("Admin");
        admin.setEmail(EMAIL_ADMIN);
        admin.setSenha(senhaAdmin);
        admin.setPerfil(Perfil.ADMIN);
        usuarioService.cadastrar(admin, empresa.getId());   // a senha é criptografada dentro do service

        log.info("Usuário {} criado na empresa {}", EMAIL_ADMIN, empresa.getId());
    }
}
