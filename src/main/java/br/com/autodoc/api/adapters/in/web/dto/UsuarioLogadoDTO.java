package br.com.autodoc.api.adapters.in.web.dto;

import br.com.autodoc.api.application.domain.Perfil;

// Quem está logado, com a empresa. Não tem a senha.
public record UsuarioLogadoDTO(Long id, String nome, String email, Perfil perfil, EmpresaResumoDTO empresa) {
}
