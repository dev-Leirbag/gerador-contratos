package br.com.autodoc.api.adapters.in.web;

import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TenantPorHeaderAdapterTest {

    @Test
    void leOTenantDoHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Tenant-Id", "3");

        TenantPorHeaderAdapter adapter = new TenantPorHeaderAdapter(request);

        assertEquals(3L, adapter.tenantId());
    }

    @Test
    void semOHeaderLancaRegraDeNegocio() {
        TenantPorHeaderAdapter adapter = new TenantPorHeaderAdapter(new MockHttpServletRequest());

        RegraNegocioException exception = assertThrows(RegraNegocioException.class, adapter::tenantId);

        assertEquals("Informe o header X-Tenant-Id", exception.getMessage());
    }
}
