package br.com.autodoc.api.application.domain;

public enum Perfil {

    ADMIN,          // administra a própria empresa: cadastra os usuários dela
    OPERADOR,       // o dia a dia: clientes, documentos e contratos
    SUPER_ADMIN     // opera a plataforma: cadastra as empresas (e vale também como ADMIN e OPERADOR)
}
