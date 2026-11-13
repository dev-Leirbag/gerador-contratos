package br.com.autodoc.api.adapters.in.web.dto;

import java.time.LocalDateTime;

// O link temporário para baixar o PDF do contrato e até quando ele funciona
public record LinkDownloadDTO(String url, LocalDateTime expiraEm) {
}
