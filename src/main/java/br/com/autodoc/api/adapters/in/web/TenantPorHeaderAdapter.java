package br.com.autodoc.api.adapters.in.web;

import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.TenantAtualPort;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * TEMPORÁRIO: lê o tenant do header X-Tenant-Id.
 * Será apagado na task de multi-tenant, quando o tenant passar a vir do token JWT.
 */
@Component
@RequiredArgsConstructor
public class TenantPorHeaderAdapter implements TenantAtualPort {

    private final HttpServletRequest request;

    @Override
    public Long tenantId() {
        String valor = request.getHeader("X-Tenant-Id");
        if (valor == null) {
            throw new RegraNegocioException("Informe o header X-Tenant-Id");
        }
        return Long.valueOf(valor);
    }
}
