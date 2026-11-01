package br.com.autodoc.api.application.domain;

import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;

public class Tenant {

    private Long id; //Identificador unico da empresa
    private String nomeFantasia; // Nome comercial da empresa
    private String cnpj; // Cadastro Nacional da Pessoa Jurídica
    private boolean ativo; // Indica se a empresa esta com acesso liberado no sistema

    public Tenant() {
    }

    public Tenant(Long id, String nomeFantasia, String cnpj, boolean ativo) {
        this.id = id;
        this.nomeFantasia = nomeFantasia;
        this.cnpj = cnpj;
        this.ativo = ativo;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNomeFantasia() {
        return nomeFantasia;
    }

    public void setNomeFantasia(String nomeFantasia) {
        this.nomeFantasia = nomeFantasia;
    }

    public String getCnpj() {
        return cnpj;
    }

    public void setCnpj(String cnpj) {
        this.cnpj = (cnpj == null) ? null : cnpj.replaceAll("\\D", "");
    }

    public boolean getAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    public void validarAtivo(){
        if (!ativo) throw new RegraNegocioException("A empresa esta inativa");
    }
}
