package br.com.autodoc.api.adapters.in.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// Uma empresa nova já nasce com o primeiro administrador: sem ele, ninguém conseguiria entrar nela
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CadastroEmpresaDTO {

    @NotNull(message = "Os dados da empresa são obrigatórios")
    @Valid
    private TenantDTO empresa;

    @NotNull(message = "Os dados do administrador são obrigatórios")
    @Valid
    private AdministradorDTO administrador;
}
