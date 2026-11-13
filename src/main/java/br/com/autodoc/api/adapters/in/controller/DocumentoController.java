package br.com.autodoc.api.adapters.in.controller;

import br.com.autodoc.api.adapters.in.service.DocumentoService;
import br.com.autodoc.api.adapters.in.web.dto.DadosExtraidosDTO;
import br.com.autodoc.api.application.domain.TipoDocumento;
import br.com.autodoc.api.application.ports.out.TenantAtualPort;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Tag(name = "Documento")
@RestController
@RequestMapping("/documentos")
@RequiredArgsConstructor
public class DocumentoController {

    private final DocumentoService documentoService;
    private final TenantAtualPort tenantAtualPort;

    // O MultipartFile é do Spring e não pode chegar no service: aqui ele só vira byte[]
    @PostMapping(path = "/extracao", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DadosExtraidosDTO> extrair(@RequestPart("frente") MultipartFile frente,
                                                     @RequestPart(value = "verso", required = false) MultipartFile verso,
                                                     @RequestParam("tipo") TipoDocumento tipoDocumento) throws IOException {
        return ResponseEntity.ok(documentoService.extrair(
                frente.getBytes(), verso != null ? verso.getBytes() : null, tipoDocumento, tenantAtualPort.tenantId()));
    }
}
