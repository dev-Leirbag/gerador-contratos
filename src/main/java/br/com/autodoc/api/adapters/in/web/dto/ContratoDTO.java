package br.com.autodoc.api.adapters.in.web.dto;

import br.com.autodoc.api.application.domain.StatusContrato;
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

    private StatusContrato status;

    @NotNull(message = "O ID do cliente é obrigatório")
    private Long clienteId;

    private String motivoErro;     // preenchido pelo sistema quando o status é ERRO (o toDomain ignora)
}
