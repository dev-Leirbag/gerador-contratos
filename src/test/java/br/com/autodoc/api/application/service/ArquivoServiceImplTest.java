package br.com.autodoc.api.application.service;

import br.com.autodoc.api.application.domain.exceptions.RecursoNaoEncontradoException;
import br.com.autodoc.api.application.ports.out.ArmazenamentoArquivoPort;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class ArquivoServiceImplTest {

    ArmazenamentoArquivoPort armazenamentoArquivoPort = mock(ArmazenamentoArquivoPort.class);
    ArquivoServiceImpl service = new ArquivoServiceImpl(armazenamentoArquivoPort);

    @Test
    void devolveOArquivoDaPropriaEmpresa() {
        when(armazenamentoArquivoPort.ler("tenants/1/contratos/9.pdf")).thenReturn(new byte[]{1, 2, 3});

        assertArrayEquals(new byte[]{1, 2, 3}, service.baixar("tenants/1/contratos/9.pdf", 1L));
    }

    @Test
    void arquivoDeOutraEmpresaDa404() {
        assertThrows(RecursoNaoEncontradoException.class, () -> service.baixar("tenants/2/contratos/9.pdf", 1L));

        verifyNoInteractions(armazenamentoArquivoPort);
    }

    @Test
    void empresa1NaoAbreOsArquivosDaEmpresa10() {
        // "tenants/10/..." também começa com "tenants/1": por isso a conferência inclui a "/"
        assertThrows(RecursoNaoEncontradoException.class, () -> service.baixar("tenants/10/contratos/9.pdf", 1L));

        verifyNoInteractions(armazenamentoArquivoPort);
    }

    @Test
    void chaveQueSobeDePastaDa404MesmoComecandoComOTenantCerto() {
        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.baixar("tenants/1/../2/contratos/9.pdf", 1L));

        verifyNoInteractions(armazenamentoArquivoPort);
    }
}
