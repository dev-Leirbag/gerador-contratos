package br.com.autodoc.api.application.ports.out;

import br.com.autodoc.api.application.domain.Cliente;
import br.com.autodoc.api.application.domain.Contrato;
import br.com.autodoc.api.application.domain.Tenant;

public interface GeradorPdfPort {

    byte[] gerar(Contrato contrato, Cliente cliente, Tenant tenant);

    // Se existe um modelo para esse tipo de contrato (conferido na criação do contrato)
    boolean temModelo(String tipoContrato);

}
