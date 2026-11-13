package br.com.autodoc.api.application.ports.out;

import br.com.autodoc.api.application.domain.Cliente;
import br.com.autodoc.api.application.domain.Contrato;
import br.com.autodoc.api.application.domain.Tenant;

public interface GeradorPdfPort {

    byte[] gerar(Contrato contrato, Cliente cliente, Tenant tenant);

}
