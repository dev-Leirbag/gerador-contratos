package br.com.autodoc.api.adapters.in.web.security;

import br.com.autodoc.api.application.ports.out.TenantAtualPort;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Coloca o tenant em todas as linhas de log da requisição: [tenant=3].
 * Sem @Component: ele é registrado na SegurancaConfig, depois do filtro que lê o token.
 */
@RequiredArgsConstructor
public class TenantNoLogFilter extends OncePerRequestFilter {

    static final String CHAVE_MDC = "tenantId";

    private final TenantAtualPort tenantAtualPort;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken tokenJwt
                    && tokenJwt.getToken().hasClaim(TenantDoTokenAdapter.CLAIM_TENANT)) {
                MDC.put(CHAVE_MDC, String.valueOf(tenantAtualPort.tenantId()));
            }
            chain.doFilter(request, response);
        } finally {
            MDC.remove(CHAVE_MDC);   // sempre limpar: a thread é reaproveitada na próxima requisição
        }
    }
}
