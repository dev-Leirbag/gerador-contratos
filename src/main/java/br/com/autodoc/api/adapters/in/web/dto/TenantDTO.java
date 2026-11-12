package br.com.autodoc.api.adapters.in.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.hibernate.validator.constraints.br.CNPJ;

@Data
@RequiredArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TenantDTO {

    private Long id; //Identificador unico da empresa

    @NotBlank(message = "O nome fantasia é obrigatório")
    private String nomeFantasia; // Nome comercial da empresa

    @NotBlank(message = "O CNPJ é obrigatório")
    @CNPJ(message = "O CNPJ informado é inválido")
    private String cnpj; // Cadastro Nacional da Pessoa Jurídica

    @NotNull(message = "O status de ativo é obrigatório")
    private Boolean ativo;
}
