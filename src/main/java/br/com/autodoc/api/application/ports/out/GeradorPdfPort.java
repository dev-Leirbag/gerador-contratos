package br.com.autodoc.api.application.ports.out;

import br.com.autodoc.api.application.domain.Cliente;
import br.com.autodoc.api.application.domain.Contrato;
import br.com.autodoc.api.application.domain.Tenant;

import java.util.List;

public interface GeradorPdfPort {

    byte[] gerar(Contrato contrato, Cliente cliente, Tenant tenant);

    // Se existe um modelo para esse tipo de contrato (conferido na criação do contrato)
    boolean temModelo(String tipoContrato);

    // Os tipos de contrato que têm modelo, em ordem alfabética. Ex.: ["PRESTACAO_SERVICO"]
    List<String> tiposDisponiveis();

}
