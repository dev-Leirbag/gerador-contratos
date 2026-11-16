package br.com.autodoc.api.infra.config;

import br.com.autodoc.api.adapters.in.service.TenantService;
import br.com.autodoc.api.adapters.in.web.dto.AdministradorDTO;
import br.com.autodoc.api.adapters.in.web.dto.CadastroEmpresaDTO;
import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;
import br.com.autodoc.api.application.domain.Perfil;
import br.com.autodoc.api.application.ports.out.UsuarioRepositoryPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Só no profile dev: cria a "Empresa Teste" com o usuário admin@teste.com na subida, para ser possível fazer
 * o primeiro login. Ele é SUPER_ADMIN: cadastra empresas e também trabalha como ADMIN da Empresa Teste.
 * A senha vem da variável de ambiente ADMIN_SENHA_INICIAL (nunca do código).
 */
@Slf4j
@Component
@Profile("dev")
public class DadosIniciaisDev implements CommandLineRunner {

    static final String EMAIL_ADMIN = "admin@teste.com";

    private final UsuarioRepositoryPort usuarioRepositoryPort;
    private final TenantService tenantService;
    private final String senhaAdmin;

    public DadosIniciaisDev(UsuarioRepositoryPort usuarioRepositoryPort, TenantService tenantService,
                            @Value("${ADMIN_SENHA_INICIAL:}") String senhaAdmin) {
        this.usuarioRepositoryPort = usuarioRepositoryPort;
        this.tenantService = tenantService;
        this.senhaAdmin = senhaAdmin;
    }

    @Override
    public void run(String... args) {
        if (!usuarioRepositoryPort.existeEmail(EMAIL_ADMIN)) {
            if (senhaAdmin.isBlank()) {
                log.warn("ADMIN_SENHA_INICIAL não definida: o usuário {} não foi criado", EMAIL_ADMIN);
                return;
            }
            criarEmpresaTeste();
        }
        promoverASuperAdmin();
    }

    private void criarEmpresaTeste() {
        TenantDTO empresa = new TenantDTO();
        empresa.setNomeFantasia("Empresa Teste");
        empresa.setCnpj("11222333000181");
        empresa.setAtivo(true);

        AdministradorDTO admin = new AdministradorDTO();
        admin.setNome("Admin");
        admin.setEmail(EMAIL_ADMIN);
        admin.setSenha(senhaAdmin);   // a senha é criptografada dentro do service

        CadastroEmpresaDTO criada = tenantService.cadastrarComAdministrador(new CadastroEmpresaDTO(empresa, admin));
        log.info("Usuário {} criado na empresa {}", EMAIL_ADMIN, criada.getEmpresa().getId());
    }

    // O admin nasce ADMIN (como todo primeiro usuário de empresa) e aqui vira SUPER_ADMIN.
    // Também promove o admin de um banco de dev criado antes de o perfil SUPER_ADMIN existir.
    private void promoverASuperAdmin() {
        usuarioRepositoryPort.buscarPorEmail(EMAIL_ADMIN)
                .filter(usuario -> usuario.getPerfil() != Perfil.SUPER_ADMIN)
                .ifPresent(usuario -> {
                    usuario.setPerfil(Perfil.SUPER_ADMIN);
                    usuarioRepositoryPort.salvar(usuario);
                    log.info("Usuário {} agora é SUPER_ADMIN", EMAIL_ADMIN);
                });
    }
}
