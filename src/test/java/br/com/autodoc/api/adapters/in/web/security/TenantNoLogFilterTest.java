package br.com.autodoc.api.adapters.in.web.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TenantNoLogFilterTest {

    TenantNoLogFilter filtro = new TenantNoLogFilter(new TenantDoTokenAdapter());

    @AfterEach
    void limparOContexto() {
        SecurityContextHolder.clearContext();
        MDC.clear();
    }

    @Test
    void duranteARequisicaoOLogTemOTenantEDepoisELimpo() throws Exception {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "HS256").subject("15").claim("tenantId", 3L).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
        AtomicReference<String> tenantNoLog = new AtomicReference<>();

        // a "próxima etapa" da requisição guarda o que estava no MDC (o que sairia em cada linha de log)
        filtro.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(),
                (request, response) -> tenantNoLog.set(MDC.get("tenantId")));

        assertEquals("3", tenantNoLog.get());   // durante a requisição: [tenant=3]
        assertNull(MDC.get("tenantId"));         // depois: limpo, a thread é reaproveitada
    }

    @Test
    void semTokenNaoColocaNadaNoLog() throws Exception {
        AtomicReference<String> tenantNoLog = new AtomicReference<>("valor-inicial");

        filtro.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(),
                (request, response) -> tenantNoLog.set(MDC.get("tenantId")));

        assertNull(tenantNoLog.get());
    }
}
