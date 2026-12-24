package br.com.autodoc.api.adapters.in.web.dto;

import br.com.autodoc.api.application.domain.StatusContrato;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.RequiredArgsConstructor;

import java.time.LocalDateTime;

@Data
@RequiredArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ContratoDTO {

    private Long id;

    @NotBlank(message = "O tipo de contrato é obrigatório")
    // O tipo vira o nome do arquivo do modelo (prestacao_servico.jrxml): só letras maiúsculas, números e _
    @Pattern(regexp = "[A-Z][A-Z0-9_]*", message = "O tipo de contrato deve ter só letras maiúsculas, números e _ (ex.: PRESTACAO_SERVICO)")
    private String tipoContrato;

    private StatusContrato status;

    @NotNull(message = "O ID do cliente é obrigatório")
    private Long clienteId;

    private String clienteNome;    // preenchido pelo sistema, só para mostrar (o toDomain ignora)

    private String motivoErro;     // preenchido pelo sistema quando o status é ERRO (o toDomain ignora)

    private LocalDateTime assinadoEm;    // preenchidos pelo sistema na assinatura (o toDomain ignora)
    private String assinadoPor;          // o nome de quem enviou o PDF assinado
}
