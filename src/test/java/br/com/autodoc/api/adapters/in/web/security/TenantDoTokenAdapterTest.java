package br.com.autodoc.api.adapters.in.web.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TenantDoTokenAdapterTest {

    TenantDoTokenAdapter adapter = new TenantDoTokenAdapter();

    @AfterEach
    void limparOContexto() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void leAEmpresaDaClaimTenantIdDoToken() {
        autenticarCom(Jwt.withTokenValue("token").header("alg", "HS256").subject("15").claim("tenantId", 3L).build());

        assertEquals(3L, adapter.tenantId());
    }

    @Test
    void tokenSemEmpresaENegado() {
        autenticarCom(Jwt.withTokenValue("token").header("alg", "HS256").subject("15").build());

        assertThrows(AccessDeniedException.class, adapter::tenantId);
    }

    @Test
    void semUsuarioAutenticadoENegado() {
        assertThrows(AccessDeniedException.class, adapter::tenantId);
    }

    private void autenticarCom(Jwt jwt) {
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }
}
