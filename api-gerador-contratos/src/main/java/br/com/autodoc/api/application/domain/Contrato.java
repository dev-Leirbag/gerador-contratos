package br.com.autodoc.api.application.domain;

public class Contrato {

    private Long id;
    private String tipoContrato;
    private String status;
    private String s3PdfUrl;
    private Long clientId;
    private Long tenantId;

    public Contrato() {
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getS3PdfUrl() {
        return s3PdfUrl;
    }

    public void setS3PdfUrl(String s3PdfUrl) {
        this.s3PdfUrl = s3PdfUrl;
    }

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
    }

    public Long getTenantId() {
        return tenantId;
    }

    public void setTenantId(Long tenantId) {
        this.tenantId = tenantId;
    }
}

