package br.com.autodoc.api.adapters.in.controller;

import br.com.autodoc.api.adapters.in.service.ArquivoService;
import br.com.autodoc.api.application.ports.out.TenantAtualPort;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Arquivo")
@RestController
@RequiredArgsConstructor
public class ArquivoController {

    private final ArquivoService arquivoService;
    private final TenantAtualPort tenantAtualPort;

    // O link de download do armazenamento local aponta para cá (o do S3 vai direto para a AWS)
    @GetMapping("/arquivos")
    public ResponseEntity<byte[]> baixar(@RequestParam String chave) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .body(arquivoService.baixar(chave, tenantAtualPort.tenantId()));
    }
}
