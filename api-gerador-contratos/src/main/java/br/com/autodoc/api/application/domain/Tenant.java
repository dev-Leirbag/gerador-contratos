package br.com.autodoc.api.application.domain;

public class Tenant {

    private Long id; //Identificador unico da empresa
    private String nomeFantasia; // Nome comercial da empresa
    private String cnpj; // Cadastro Nacional da Pessoa Jurídica
    private Boolean ativo; // Indica se a empresa esta com acesso liberado no sistema

    public Tenant() {
    }

    public Tenant(Long id, String nomeFantasia, String cnpj, Boolean ativo) {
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
        this.cnpj = cnpj;
    }

    public Boolean getAtivo() {
        return ativo;
    }

    public void setAtivo(Boolean ativo) {
        this.ativo = ativo;
    }
}
