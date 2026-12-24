package br.com.autodoc.api.adapters.in.controller;

import br.com.autodoc.api.adapters.in.service.ContratoService;
import br.com.autodoc.api.adapters.in.service.GeracaoContratoService;
import br.com.autodoc.api.adapters.in.web.dto.ContratoDTO;
import br.com.autodoc.api.adapters.in.web.dto.LinkDownloadDTO;
import br.com.autodoc.api.application.domain.Pagina;
import br.com.autodoc.api.application.domain.StatusContrato;
import br.com.autodoc.api.application.ports.out.TenantAtualPort;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Contrato")
@RestController
@RequestMapping("/contratos")
@RequiredArgsConstructor
public class ContratoController {

    private final ContratoService contratoService;
    private final GeracaoContratoService geracaoContratoService;
    private final TenantAtualPort tenantAtualPort;

    @PostMapping
    public ResponseEntity<ContratoDTO> criar(@RequestBody @Valid ContratoDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(contratoService.criar(dto, tenantAtualPort.tenantId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ContratoDTO> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(contratoService.buscarPorId(id, tenantAtualPort.tenantId()));
    }

    @GetMapping
    public ResponseEntity<Pagina<ContratoDTO>> listar(@RequestParam(required = false) StatusContrato status,
                                      @RequestParam(defaultValue = "0") int pagina,
                                      @RequestParam(defaultValue = "20") int tamanho) {
        return ResponseEntity.ok(contratoService.listar(tenantAtualPort.tenantId(), status, pagina, tamanho));
    }

    // Um caminho fixo vence um com variável: o Spring escolhe este antes do /{id}
    @GetMapping("/tipos")
    public ResponseEntity<List<String>> tiposDisponiveis() {
        return ResponseEntity.ok(contratoService.tiposDisponiveis());
    }

    @PostMapping("/{id}/cancelar")
    public ResponseEntity<ContratoDTO> cancelar(@PathVariable Long id) {
        return ResponseEntity.ok(contratoService.cancelar(id, tenantAtualPort.tenantId()));
    }

    @PostMapping("/{id}/assinar")
    public ResponseEntity<ContratoDTO> assinar(@PathVariable Long id) {
        return ResponseEntity.ok(contratoService.assinar(id, tenantAtualPort.tenantId()));
    }

    @PostMapping("/{id}/gerar")
    public ResponseEntity<ContratoDTO> gerar(@PathVariable Long id) {
        return ResponseEntity.ok(geracaoContratoService.gerar(id, tenantAtualPort.tenantId()));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<LinkDownloadDTO> baixar(@PathVariable Long id) {
        return ResponseEntity.ok(geracaoContratoService.baixar(id, tenantAtualPort.tenantId()));
    }
}
