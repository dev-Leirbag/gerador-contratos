package br.com.autodoc.api.application.domain;

import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TenantTest {

    private Tenant tenant;

    @BeforeEach
    void setUp() {
        tenant = new Tenant();
        tenant.setAtivo(false);
    }

    @Test
    void tenantInativoNaoPodeOperar(){
        RegraNegocioException exception = assertThrows(RegraNegocioException.class, () -> tenant.validarAtivo());

        assertEquals("A empresa esta inativa", exception.getMessage());
    }

}