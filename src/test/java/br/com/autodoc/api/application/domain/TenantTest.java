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

    @Test
    void CnpjGuardaSoComNumeros(){
        tenant.setCnpj("12.345.678/0001-90");
        assertEquals("12345678000190", tenant.getCnpj());
    }

}