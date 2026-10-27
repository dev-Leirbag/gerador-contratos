package br.com.autodoc.api.application.domain;

public enum StatusContrato {

    PENDENTE,   // criado, esperando a geração do PDF
    GERANDO,    // o PDF está sendo gerado agora
    GERADO,     // PDF pronto para download
    ERRO,       // a geração falhou (o motivo fica em motivoErro)
    ASSINADO,   // o cliente assinou — estado final
    CANCELADO   // cancelado — estado final
}
