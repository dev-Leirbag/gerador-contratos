package br.com.autodoc.api.fluxo;

import br.com.autodoc.api.TesteIntegracaoBase;
import br.com.autodoc.api.adapters.in.service.TenantService;
import br.com.autodoc.api.application.domain.Pagina;
import br.com.autodoc.api.application.domain.Perfil;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;
import br.com.autodoc.api.application.ports.out.UsuarioRepositoryPort;
import br.com.autodoc.api.infra.config.PrimeiroAcessoProd;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;

/**
 * A empresa, o usuário e a promoção a SUPER_ADMIN são uma coisa só. Para provar, a promoção falha DEPOIS de os dois
 * primeiros terem sido salvos: eles têm que sumir junto. Senão, a próxima subida acharia a empresa e não faria mais nada.
 * NÃO é @Transactional de propósito, como o CadastroEmpresaTransacaoTest.
 */
class PrimeiroAcessoTransacaoTest extends TesteIntegracaoBase {

    static final String EMAIL = "dono@transacaodoacesso.com";
    static final String CNPJ = "19131243000197";

    // São os beans de verdade, mas dá para trocar a resposta de um método
    @MockitoSpyBean
    UsuarioRepositoryPort usuarioRepositoryPort;

    @MockitoSpyBean
    TenantRepositoryPort tenantRepositoryPort;

    @Autowired
    TenantService tenantService;

    @Autowired
    Validator validator;

    @Autowired
    TransactionTemplate transactionTemplate;

    @Test
    void seAPromocaoFalharNadaFicaGravado() {
        doReturn(new Pagina<>(List.of(), 0, 1, 0)).when(tenantRepositoryPort).listar(0, 1);    // como se o banco estivesse vazio
        doThrow(new IllegalStateException("o banco caiu")).when(usuarioRepositoryPort)
                .salvar(argThat(usuario -> usuario != null && usuario.getPerfil() == Perfil.SUPER_ADMIN));
        PrimeiroAcessoProd primeiroAcessoProd = new PrimeiroAcessoProd(usuarioRepositoryPort, tenantRepositoryPort,
                tenantService, validator, transactionTemplate, EMAIL, "Senha@123", "Minha Empresa", CNPJ);

        assertThrows(IllegalStateException.class, primeiroAcessoProd::run);

        assertFalse(tenantRepositoryPort.existeCnpj(CNPJ), "a empresa ficou gravada");
        assertFalse(usuarioRepositoryPort.existeEmail(EMAIL), "o usuário ficou gravado");
    }
}
