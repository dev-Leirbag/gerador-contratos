package br.com.autodoc.api.application.ports.out;

public interface CriptografiaSenhaPort {
    String criptografar(String senha);
    boolean confere(String senha, String senhaCriptografada);
}
