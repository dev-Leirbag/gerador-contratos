package br.com.autodoc.api.application.domain;

import java.util.List;

public record Pagina<T>(List<T> itens, int pagina, int tamanho, long total) {}
