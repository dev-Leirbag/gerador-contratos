package br.com.autodoc.api.adapters.in.controller;

import br.com.autodoc.api.adapters.in.service.AutenticacaoService;
import br.com.autodoc.api.adapters.in.web.dto.LoginDTO;
import br.com.autodoc.api.adapters.in.web.dto.TokenDTO;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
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

    @PostMapping("/login")
    public ResponseEntity<TokenDTO> login(@RequestBody @Valid LoginDTO dto) {
        return ResponseEntity.ok(autenticacaoService.autenticar(dto));
    }
}
