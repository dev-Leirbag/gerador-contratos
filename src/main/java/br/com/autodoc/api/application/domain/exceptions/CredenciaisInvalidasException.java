package br.com.autodoc.api.application.domain.exceptions;

// A mesma mensagem para "e-mail não existe" e "senha errada": assim ninguém descobre quais e-mails estão cadastrados
public class CredenciaisInvalidasException extends RuntimeException {
    public CredenciaisInvalidasException() {
        super("E-mail ou senha inválidos");
    }
}
