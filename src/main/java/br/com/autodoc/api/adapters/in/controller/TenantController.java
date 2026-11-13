package br.com.autodoc.api.adapters.in.controller;

import br.com.autodoc.api.adapters.in.service.TenantService;
import br.com.autodoc.api.adapters.in.web.dto.CadastroEmpresaDTO;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Empresa")
@RestController
@RequestMapping("/tenants")
@RequiredArgsConstructor
public class TenantController {

    private final TenantService tenantService;

    // Só quem opera a plataforma cria empresas. A empresa já nasce com o primeiro administrador.
    // Não usa o tenant atual: a empresa ainda não existe
    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<CadastroEmpresaDTO> cadastrar(@RequestBody @Valid CadastroEmpresaDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tenantService.cadastrarComAdministrador(dto));
    }
}
