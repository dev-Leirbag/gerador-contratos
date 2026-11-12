package br.com.autodoc.api.adapters.in.controller;

import br.com.autodoc.api.adapters.in.service.ClienteService;
import br.com.autodoc.api.adapters.in.web.dto.ClienteDTO;
import br.com.autodoc.api.application.domain.Pagina;
import br.com.autodoc.api.application.ports.out.TenantAtualPort;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@Tag(name = "Cliente")
@RestController
@RequestMapping("/clientes")
@RequiredArgsConstructor
public class ClienteController {

    private final ClienteService clienteService;
    private final TenantAtualPort tenantAtualPort;

    @PostMapping
    public ResponseEntity<ClienteDTO> cadastrar(@RequestBody @Valid ClienteDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(clienteService.cadastrar(dto, tenantAtualPort.tenantId()));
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
}
