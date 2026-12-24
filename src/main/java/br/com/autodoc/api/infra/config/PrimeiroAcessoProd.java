package br.com.autodoc.api.infra.config;

import br.com.autodoc.api.adapters.in.service.TenantService;
import br.com.autodoc.api.adapters.in.web.dto.AdministradorDTO;
import br.com.autodoc.api.adapters.in.web.dto.CadastroEmpresaDTO;
import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;
import br.com.autodoc.api.application.domain.Perfil;
import br.com.autodoc.api.application.domain.Usuario;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;
import br.com.autodoc.api.application.ports.out.UsuarioRepositoryPort;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Só no profile prod: com o banco vazio, cria a primeira empresa e o primeiro SUPER_ADMIN na subida.
 * Sem isso ninguém conseguiria entrar, porque só um SUPER_ADMIN cadastra empresas.
 * Depois que existe alguma empresa, esta classe não faz mais nada.
 */
@Slf4j
@Component
@Profile("prod")
public class PrimeiroAcessoProd implements CommandLineRunner {

    private final UsuarioRepositoryPort usuarioRepositoryPort;
    private final TenantRepositoryPort tenantRepositoryPort;
    private final TenantService tenantService;
    private final Validator validator;
    private final TransactionTemplate transactionTemplate;
    private final String email;
    private final String senha;
    private final String nomeEmpresa;
    private final String cnpj;

    public PrimeiroAcessoProd(UsuarioRepositoryPort usuarioRepositoryPort, TenantRepositoryPort tenantRepositoryPort,
                              TenantService tenantService, Validator validator, TransactionTemplate transactionTemplate,
                              @Value("${app.primeiro-acesso.email}") String email,
                              @Value("${app.primeiro-acesso.senha}") String senha,
                              @Value("${app.primeiro-acesso.empresa}") String nomeEmpresa,
                              @Value("${app.primeiro-acesso.cnpj}") String cnpj) {
        this.usuarioRepositoryPort = usuarioRepositoryPort;
        this.tenantRepositoryPort = tenantRepositoryPort;
        this.tenantService = tenantService;
        this.validator = validator;
        this.transactionTemplate = transactionTemplate;
        this.email = email;
        this.senha = senha;
        this.nomeEmpresa = nomeEmpresa;
        this.cnpj = cnpj;
    }

    @Override
    public void run(String... args) {
        if (tenantRepositoryPort.listar(0, 1).total() > 0) {
            return;     // não é a primeira subida: não cria nem muda nada
        }
        List<String> faltando = variaveisFaltando();
        if (!faltando.isEmpty()) {
            log.warn("O banco está vazio e ninguém consegue entrar. Para criar o primeiro acesso, preencha: {}", faltando);
            return;
        }
        CadastroEmpresaDTO cadastro = montarCadastro();
        validar(cadastro);

        // Numa transação só: se a API cair no meio, não sobra um usuário que nunca vira SUPER_ADMIN
        transactionTemplate.executeWithoutResult(transacao -> {
            tenantService.cadastrarComAdministrador(cadastro);
            promoverASuperAdmin();
        });
        log.info("Primeiro acesso criado");     // sem o e-mail e sem a senha no log
    }

    private List<String> variaveisFaltando() {
        Map<String, String> variaveis = new LinkedHashMap<>();
        variaveis.put("ADMIN_EMAIL", email);
        variaveis.put("ADMIN_SENHA_INICIAL", senha);
        variaveis.put("EMPRESA_NOME", nomeEmpresa);
        variaveis.put("EMPRESA_CNPJ", cnpj);
        return variaveis.entrySet().stream()
                .filter(variavel -> variavel.getValue().isBlank())
                .map(Map.Entry::getKey)
                .toList();
    }

    private CadastroEmpresaDTO montarCadastro() {
        TenantDTO empresa = new TenantDTO();
        empresa.setNomeFantasia(nomeEmpresa);
        empresa.setCnpj(cnpj);
        empresa.setAtivo(true);

        AdministradorDTO administrador = new AdministradorDTO();
        administrador.setNome("Administrador");
        administrador.setEmail(email);
        administrador.setSenha(senha);   // a senha é criptografada dentro do service
        return new CadastroEmpresaDTO(empresa, administrador);
    }

    // No endpoint, quem confere o CNPJ e o e-mail é o @Valid do controller. Aqui não tem controller.
    // Um valor errado impede a API de subir: melhor do que criar uma empresa com o CNPJ digitado errado
    private void validar(CadastroEmpresaDTO cadastro) {
        String erros = validator.validate(cadastro).stream()
                .map(ConstraintViolation::getMessage)
                .sorted()
                .collect(Collectors.joining("; "));
        if (!erros.isEmpty()) {
            throw new IllegalStateException("O primeiro acesso não foi criado: " + erros);
        }
    }

    // Todo primeiro usuário de empresa nasce ADMIN: aqui ele vira SUPER_ADMIN
    private void promoverASuperAdmin() {
        Usuario usuario = usuarioRepositoryPort.buscarPorEmail(email).orElseThrow();
        usuario.setPerfil(Perfil.SUPER_ADMIN);
        usuarioRepositoryPort.salvar(usuario);
    }
}
