package br.com.autodoc.api.adapters.out.security;

import br.com.autodoc.api.application.ports.out.CriptografiaSenhaPort;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class BCryptSenhaAdapter implements CriptografiaSenhaPort {

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();

    @Override
    public String criptografar(String senha) {
        return encoder.encode(senha);
    }

    @Override
    public boolean confere(String senha, String senhaCriptografada) {
        return encoder.matches(senha, senhaCriptografada);
    }
}
