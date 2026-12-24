package br.com.autodoc.api.application.domain;

import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;

import java.time.LocalDateTime;
import java.util.List;

public class Contrato {

    private Long id;
    private String tipoContrato;
    private StatusContrato status;
    private String chavePdf;
    private String motivoErro;
    private Long clienteId;
    private Long tenantId;

    // A prova da assinatura
    private String chavePdfAssinado;
    private String hashPdfOriginal;
    private String hashPdfAssinado;
    private LocalDateTime assinadoEm;
    private Long assinadoPor;      // o id do usuário que enviou o PDF assinado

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

    public String getChavePdfAssinado() {
        return chavePdfAssinado;
    }

    public void setChavePdfAssinado(String chavePdfAssinado) {
        this.chavePdfAssinado = chavePdfAssinado;
    }

    public String getHashPdfOriginal() {
        return hashPdfOriginal;
    }

    public void setHashPdfOriginal(String hashPdfOriginal) {
        this.hashPdfOriginal = hashPdfOriginal;
    }

    public String getHashPdfAssinado() {
        return hashPdfAssinado;
    }

    public void setHashPdfAssinado(String hashPdfAssinado) {
        this.hashPdfAssinado = hashPdfAssinado;
    }

    public LocalDateTime getAssinadoEm() {
        return assinadoEm;
    }

    public void setAssinadoEm(LocalDateTime assinadoEm) {
        this.assinadoEm = assinadoEm;
    }

    public Long getAssinadoPor() {
        return assinadoPor;
    }

    public void setAssinadoPor(Long assinadoPor) {
        this.assinadoPor = assinadoPor;
    }

    public void iniciarGeracao(){
        exigirStatus(StatusContrato.PENDENTE, StatusContrato.ERRO);
        status = StatusContrato.GERANDO;
        motivoErro = null;
    }

    public void concluirGeracao(String chavePdf, String hashPdfOriginal){
        exigirStatus(StatusContrato.GERANDO);
        this.chavePdf = chavePdf;
        this.hashPdfOriginal = hashPdfOriginal;
        status = StatusContrato.GERADO;
    }

    public void registrarErro(String motivo){
        exigirStatus(StatusContrato.GERANDO);
        motivoErro = motivo;
        status = StatusContrato.ERRO;
    }

    // Conferido também ANTES de guardar o arquivo: senão, assinar de novo trocaria o PDF que já é a prova
    public void validarParaAssinatura(){
        exigirStatus(StatusContrato.GERADO);
    }

    public void marcarComoAssinado(String chavePdfAssinado, String hashPdfAssinado, Long usuarioId, LocalDateTime agora){
        validarParaAssinatura();
        if (chavePdfAssinado == null || hashPdfAssinado == null) {
            throw new RegraNegocioException("Envie o PDF assinado");
        }
        this.chavePdfAssinado = chavePdfAssinado;
        this.hashPdfAssinado = hashPdfAssinado;
        this.assinadoPor = usuarioId;
        this.assinadoEm = agora;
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

