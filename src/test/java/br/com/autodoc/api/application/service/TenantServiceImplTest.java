package br.com.autodoc.api.application.service;

import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;
import br.com.autodoc.api.adapters.in.web.mapper.TenantDTOMapper;
import br.com.autodoc.api.application.domain.Tenant;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class TenantServiceImplTest {

    TenantRepositoryPort tenantRepositoryPort = mock(TenantRepositoryPort.class);
    TenantServiceImpl service = new TenantServiceImpl(tenantRepositoryPort,
            Mappers.getMapper(TenantDTOMapper.class));

    @Test
    void cadastraEmpresaNova() {
        when(tenantRepositoryPort.existeCnpj("11222333000181")).thenReturn(false);
        // o mock devolve a mesma empresa que recebeu, como se o banco tivesse salvo
        when(tenantRepositoryPort.salvar(any(Tenant.class))).thenAnswer(chamada -> chamada.getArgument(0));

        TenantDTO resultado = service.cadastrar(dto("11222333000181"));

        assertEquals("Empresa Teste", resultado.getNomeFantasia());
        assertEquals("11222333000181", resultado.getCnpj());

        ArgumentCaptor<Tenant> salvo = ArgumentCaptor.forClass(Tenant.class);
        verify(tenantRepositoryPort).salvar(salvo.capture());
        assertEquals("11222333000181", salvo.getValue().getCnpj());
        assertTrue(salvo.getValue().getAtivo());
    }

    @Test
    void naoCadastraCnpjRepetido() {
        when(tenantRepositoryPort.existeCnpj("11222333000181")).thenReturn(true);

        RegraNegocioException exception = assertThrows(RegraNegocioException.class,
                () -> service.cadastrar(dto("11222333000181")));

        assertEquals("Já existe um CNPJ cadastrado", exception.getMessage());
        verify(tenantRepositoryPort, never()).salvar(any());
    }

    // ---------- helper ----------

    private TenantDTO dto(String cnpj) {
        TenantDTO d = new TenantDTO();
        d.setNomeFantasia("Empresa Teste");
        d.setCnpj(cnpj);
        d.setAtivo(true);
        return d;
    }

}
