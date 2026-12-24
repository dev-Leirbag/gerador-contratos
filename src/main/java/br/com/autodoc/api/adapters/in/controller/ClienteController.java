package br.com.autodoc.api.adapters.in.controller;

import br.com.autodoc.api.adapters.in.service.ClienteService;
import br.com.autodoc.api.adapters.in.service.DocumentoService;
import br.com.autodoc.api.adapters.in.web.dto.ClienteDTO;
import br.com.autodoc.api.adapters.in.web.dto.ConferenciaNomeMaeDTO;
import br.com.autodoc.api.application.domain.Pagina;
import br.com.autodoc.api.application.domain.TipoDocumento;
import br.com.autodoc.api.application.ports.out.TenantAtualPort;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;


@Tag(name = "Cliente")
@RestController
@RequestMapping("/clientes")
@RequiredArgsConstructor
public class ClienteController {

    private final ClienteService clienteService;
    private final DocumentoService documentoService;
    private final TenantAtualPort tenantAtualPort;

    @PostMapping
    public ResponseEntity<ClienteDTO> cadastrar(@RequestBody @Valid ClienteDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clienteService.cadastrar(dto, tenantAtualPort.tenantId()));
    }

    // Lê o documento e já cadastra. Com algo a conferir, dá 422 com os dados lidos, e nada é salvo
    @PostMapping(path = "/a-partir-do-documento", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ClienteDTO> cadastrarAPartirDoDocumento(@RequestPart("frente") MultipartFile frente,
                                                                  @RequestPart(value = "verso", required = false) MultipartFile verso,
                                                                  @RequestParam("tipo") TipoDocumento tipoDocumento) throws IOException {
        return ResponseEntity.status(HttpStatus.CREATED).body(documentoService.cadastrarAPartirDoDocumento(
                frente.getBytes(), verso != null ? verso.getBytes() : null, tipoDocumento, tenantAtualPort.tenantId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ClienteDTO> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(clienteService.buscarPorId(id, tenantAtualPort.tenantId()));
    }

    @GetMapping
    public ResponseEntity<Pagina<ClienteDTO>> listar(@RequestParam(defaultValue = "0") int pagina,
                                     @RequestParam(defaultValue = "20") int tamanho) {
        return ResponseEntity.ok(clienteService.listar(tenantAtualPort.tenantId(), pagina, tamanho));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ClienteDTO> atualizar(@PathVariable Long id, @RequestBody @Valid ClienteDTO dto) {
        return ResponseEntity.ok(clienteService.atualizar(id, dto, tenantAtualPort.tenantId()));
    }

    @PatchMapping("/{id}/conferir-nome-mae")
    public ResponseEntity<ClienteDTO> conferirNomeMae(@PathVariable Long id, @RequestBody @Valid ConferenciaNomeMaeDTO dto) {
        return ResponseEntity.ok(clienteService.conferirNomeMae(id, dto.nomeMae(), tenantAtualPort.tenantId()));
    }
}
