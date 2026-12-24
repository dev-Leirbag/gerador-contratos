package br.com.autodoc.api.adapters.in.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// O nome da mãe conferido no documento: o mesmo que o OCR leu ou o corrigido
public record ConferenciaNomeMaeDTO(
        @NotBlank(message = "O nome da mãe é obrigatório")
        @Size(max = 255, message = "O nome da mãe pode ter no máximo 255 caracteres")
        String nomeMae) {

    @Override
    public String toString() {
        return "ConferenciaNomeMaeDTO[nomeMae=***]";   // LGPD: não aparece em logs
    }
}
