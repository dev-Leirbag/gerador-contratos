package br.com.autodoc.api.adapters.in.controller;

import br.com.autodoc.api.adapters.in.service.TenantService;
import br.com.autodoc.api.adapters.in.web.dto.CadastroEmpresaDTO;
import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;
import br.com.autodoc.api.application.domain.Pagina;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

    // Lista TODAS as empresas (as outras listagens filtram pela empresa do token). Por isso é só do SUPER_ADMIN
    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Pagina<TenantDTO>> listar(@RequestParam(defaultValue = "0") int pagina,
                                                    @RequestParam(defaultValue = "20") int tamanho) {
        return ResponseEntity.ok(tenantService.listar(pagina, tamanho));
    }
}
