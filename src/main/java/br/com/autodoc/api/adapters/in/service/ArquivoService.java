package br.com.autodoc.api.adapters.in.service;

public interface ArquivoService {

    // Devolve o arquivo guardado com essa chave, se ele for da empresa de quem pediu
    byte[] baixar(String chave, Long tenantId);
}
