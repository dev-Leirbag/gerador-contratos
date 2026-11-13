package br.com.autodoc.api.adapters.in.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginDTO(

        @NotBlank(message = "O e-mail é obrigatório")
        @Email(message = "O email informado é inválido")
        String email,

        @NotBlank(message = "A senha é obrigatória")
        String senha) {

    // O toString padrão de um record mostra todos os campos, inclusive a senha. Este não mostra.
    @Override
    public String toString() {
        return "LoginDTO[email=" + email + "]";
    }
}
