package br.com.autodoc.api.adapters.in.web.security;

import br.com.autodoc.api.application.ports.out.TenantAtualPort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * A empresa vem do token (claim "tenantId"), e não de um header que o cliente poderia trocar.
 * Como os controllers usam a interface TenantAtualPort, nenhum controller precisou mudar.
 */
@Component
public class TenantDoTokenAdapter implements TenantAtualPort {

    static final String CLAIM_TENANT = "tenantId";

    @Override
    public Long tenantId() {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (!(autenticacao instanceof JwtAuthenticationToken tokenJwt) || !tokenJwt.getToken().hasClaim(CLAIM_TENANT)) {
            throw new AccessDeniedException("O token não informa a empresa");
        }
        return ((Number) tokenJwt.getToken().getClaim(CLAIM_TENANT)).longValue();
    }
}
