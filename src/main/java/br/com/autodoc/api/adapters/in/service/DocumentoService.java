package br.com.autodoc.api.adapters.in.service;

import br.com.autodoc.api.adapters.in.web.dto.ClienteDTO;
import br.com.autodoc.api.adapters.in.web.dto.DadosExtraidosDTO;
import br.com.autodoc.api.application.domain.TipoDocumento;

public interface DocumentoService {

    // o verso pode ser null (a CNH é uma página só)
    DadosExtraidosDTO extrair(byte[] frente, byte[] verso, TipoDocumento tipoDocumento, Long tenantId);

    // Lê e já cadastra o cliente. Se algum campo precisar de revisão, lança RevisaoNecessariaException e não salva nada
    ClienteDTO cadastrarAPartirDoDocumento(byte[] frente, byte[] verso, TipoDocumento tipoDocumento, Long tenantId);
}
