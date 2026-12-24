package br.com.autodoc.api.adapters.in.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.ToString;
import lombok.RequiredArgsConstructor;
import org.hibernate.validator.constraints.br.CPF;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;

@Data
@RequiredArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ClienteDTO {

    private Long id;

    @NotBlank(message = "O nome completo é obrigatório")
    private String nomeCompleto;

    @CPF(message = "O CPF informado é inválido")
    @NotBlank(message = "O CPF é obrigatório")
    @ToString.Exclude   // LGPD: não aparece em logs
    private String cpf;

    @NotBlank(message = "O RG é obrigatório")
    @ToString.Exclude   // LGPD: não aparece em logs
    private String rg;

    @NotBlank(message = "O órgão emissor é obrigatório")
    private String orgaoEmissor;

    @NotNull(message = "A data de emissão é obrigatória")
    private LocalDate dataEmissao;

    // Opcional: a CNH tem validade, o RG não
    private LocalDate dataValidade;

    @NotNull(message = "A data de nascimento é obrigatória")
    private LocalDate dataNascimento;

    @NotBlank(message = "O nome da mãe é obrigatório")
    @ToString.Exclude   // LGPD: não aparece em logs
    private String nomeMae;

    // Preenchido pelo sistema (o toDomain ignora): false = cadastrado pelo documento e ainda sem conferência
    private Boolean nomeMaeConferido;

    @NotBlank(message = "A naturalidade é obrigatória")
    private String naturalidade;
}
