package br.com.autodoc.api.adapters.in.controller;

import br.com.autodoc.api.adapters.in.service.AutenticacaoService;
import br.com.autodoc.api.adapters.in.web.dto.LoginDTO;
import br.com.autodoc.api.adapters.in.web.dto.TokenDTO;
import br.com.autodoc.api.adapters.in.web.dto.UsuarioLogadoDTO;
import br.com.autodoc.api.application.ports.out.TenantAtualPort;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Login")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AutenticacaoService autenticacaoService;
    private final TenantAtualPort tenantAtualPort;

    @PostMapping("/login")
    public ResponseEntity<TokenDTO> login(@RequestBody @Valid LoginDTO dto) {
        return ResponseEntity.ok(autenticacaoService.autenticar(dto));
    }

    // @AuthenticationPrincipal: o Spring entrega o token já conferido. O "sub" é o id do usuário
    @GetMapping("/me")
    public ResponseEntity<UsuarioLogadoDTO> usuarioLogado(@AuthenticationPrincipal Jwt token) {
        return ResponseEntity.ok(autenticacaoService.usuarioLogado(Long.valueOf(token.getSubject()), tenantAtualPort.tenantId()));
    }
}
