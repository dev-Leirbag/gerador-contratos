package br.com.autodoc.api.adapters.in.controller;

import br.com.autodoc.api.adapters.in.service.UsuarioService;
import br.com.autodoc.api.adapters.in.web.dto.UsuarioDTO;
import br.com.autodoc.api.application.domain.Pagina;
import br.com.autodoc.api.application.ports.out.TenantAtualPort;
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


@Tag(name = "Usuário")
@RestController
@RequestMapping("/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final TenantAtualPort tenantAtualPort;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")   // só ADMIN cadastra usuários
    public ResponseEntity<UsuarioDTO> cadastrar(@RequestBody @Valid UsuarioDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.cadastrar(dto, tenantAtualPort.tenantId()));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")   // só ADMIN vê os usuários, e só os da empresa dele
    public ResponseEntity<Pagina<UsuarioDTO>> listar(@RequestParam(defaultValue = "0") int pagina,
                                                     @RequestParam(defaultValue = "20") int tamanho) {
        return ResponseEntity.ok(usuarioService.listar(tenantAtualPort.tenantId(), pagina, tamanho));
    }
}
