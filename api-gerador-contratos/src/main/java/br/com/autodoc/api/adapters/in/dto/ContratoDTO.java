package br.com.autodoc.api.adapters.in.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;

@Data
@RequiredArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ContratoDTO {

    private Long id;

    @NotBlank(message = "O tipo de contrato é obrigatório")
    private String tipoContrato;

    private String status;

    private String s3PdfUrl;

    @NotNull(message = "O ID do cliente é obrigatório")
    private Long clientId;
}
