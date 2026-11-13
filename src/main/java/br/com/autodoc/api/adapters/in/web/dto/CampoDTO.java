package br.com.autodoc.api.adapters.in.web.dto;

import br.com.autodoc.api.application.domain.CampoExtraido;

// Um campo lido do documento: o valor, a confiança do OCR (0 a 100) e se o usuário precisa conferir
public record CampoDTO(String valor, double confianca, boolean revisar) {

    static CampoDTO de(CampoExtraido campo) {
        return new CampoDTO(campo.valor(), campo.confianca(), campo.precisaRevisar());
    }
}
