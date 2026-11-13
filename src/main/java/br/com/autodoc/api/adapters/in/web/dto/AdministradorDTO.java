package br.com.autodoc.api.adapters.in.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.ToString;

// O primeiro usuário de uma empresa nova. O perfil não vem no pedido: é sempre ADMIN.
@Data
@RequiredArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AdministradorDTO {

    private Long id;

    @NotBlank(message = "O nome do administrador é obrigatório")
    private String nome;

    @NotBlank(message = "O e-mail do administrador é obrigatório")
    @Email(message = "O e-mail do administrador é inválido")
    private String email;

    @NotBlank(message = "A senha do administrador é obrigatória")
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)   // nunca volta na resposta
    @ToString.Exclude                                        // e nunca aparece em logs
    private String senha;
}
