package br.com.autodoc.api.application.domain;

import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;

import java.util.List;

public class Contrato {

    private Long id;
    private String tipoContrato;
    private StatusContrato status;
    private String chavePdf;
    private String motivoErro;
    private Long clienteId;
    private Long tenantId;

    public Contrato() {
    }

    public static Contrato novo(String tipoContrato, Long clienteId, Long tenantId){
        Contrato c = new Contrato();
        c.tipoContrato = tipoContrato;
        c.clienteId = clienteId;
        c.tenantId = tenantId;
        c.status = StatusContrato.PENDENTE;
        return c;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTipoContrato() {
        return tipoContrato;
    }

    public void setTipoContrato(String tipoContrato) {
        this.tipoContrato = tipoContrato;
    }

    public String getChavePdf() {
        return chavePdf;
    }

    public void setChavePdf(String chavePdf) {
        this.chavePdf = chavePdf;
    }

    public String getMotivoErro() {
        return motivoErro;
    }

    public void setMotivoErro(String motivoErro) {
        this.motivoErro = motivoErro;
    }

    public StatusContrato getStatus() {
        return status;
    }

    public void setStatus(StatusContrato status) {
        this.status = status;
    }

    public Long getClienteId() {
        return clienteId;
    }

    public void setClienteId(Long clienteId) {
        this.clienteId = clienteId;
    }

    public Long getTenantId() {
        return tenantId;
    }

    public void setTenantId(Long tenantId) {
        this.tenantId = tenantId;
    }

    public void iniciarGeracao(){
        exigirStatus(StatusContrato.PENDENTE, StatusContrato.ERRO);
        status = StatusContrato.GERANDO;
        motivoErro = null;
    }

    public void concluirGeracao(String chavePdf){
        exigirStatus(StatusContrato.GERANDO);
        this.chavePdf = chavePdf;
        status = StatusContrato.GERADO;
    }

    public void registrarErro(String motivo){
        exigirStatus(StatusContrato.GERANDO);
        motivoErro = motivo;
        status = StatusContrato.ERRO;
    }

    public void marcarComoAssinado(){
        exigirStatus(StatusContrato.GERADO);
        status = StatusContrato.ASSINADO;
    }

    public void cancelar(){
        exigirStatus(StatusContrato.PENDENTE, StatusContrato.GERADO, StatusContrato.ERRO);
        status = StatusContrato.CANCELADO;
    }

    private void exigirStatus(StatusContrato... permitidos){
        if (!List.of(permitidos).contains(status)){
            throw new RegraNegocioException(
                    "Não foi possivel fazer essa operação com um contrato " + status
            );
        }
    }
}

