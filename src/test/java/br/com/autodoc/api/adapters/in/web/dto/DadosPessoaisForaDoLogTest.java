package br.com.autodoc.api.adapters.in.web.dto;

import org.junit.jupiter.api.Test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;

/**
 * LGPD: o toString aparece nos logs, então ele não pode mostrar CPF, RG, nome da mãe nem senha.
 */
class DadosPessoaisForaDoLogTest {

    @Test
    void oClienteNaoMostraCpfRgNemNomeDaMae() {
        ClienteDTO cliente = new ClienteDTO();
        cliente.setNomeCompleto("Maria da Silva");
        cliente.setCpf("52998224725");
        cliente.setRg("1234567");
        cliente.setNomeMae("Ana Souza");

        String noLog = cliente.toString();

        assertThat(noLog, containsString("Maria da Silva"));   // o resto continua aparecendo
        assertThat(noLog, not(containsString("52998224725")));
        assertThat(noLog, not(containsString("1234567")));
        assertThat(noLog, not(containsString("Ana Souza")));
    }

    @Test
    void oUsuarioNaoMostraASenha() {
        UsuarioDTO usuario = new UsuarioDTO();
        usuario.setEmail("ana@teste.com");
        usuario.setSenha("Senha@123");

        assertThat(usuario.toString(), not(containsString("Senha@123")));
    }

    @Test
    void oLoginNaoMostraASenha() {
        assertThat(new LoginDTO("ana@teste.com", "Senha@123").toString(), not(containsString("Senha@123")));
    }
}
