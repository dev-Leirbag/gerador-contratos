package br.com.autodoc.api;

import br.com.autodoc.api.application.ports.out.ArmazenamentoArquivoPort;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Guarda os arquivos num Map, em memória. Zero AWS.
 * A TesteIntegracaoBase registra esta classe como o bean da port em todos os testes de integração.
 * Só vale com app.storage.provider=nenhum: um teste que troca para "local" usa o disco de verdade.
 */
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "nenhum")
public class ArmazenamentoFalso implements ArmazenamentoArquivoPort {

    private final Map<String, byte[]> arquivos = new HashMap<>();

    @Override
    public void salvar(String chave, byte[] conteudo, String tipoConteudo) {
        arquivos.put(chave, conteudo);
    }

    @Override
    public String gerarLinkTemporario(String chave, Duration validade) {
        return "http://falso/" + chave;
    }

    @Override
    public void apagar(String chave) {
        arquivos.remove(chave);
    }

    @Override
    public byte[] ler(String chave) {
        return arquivos.get(chave);
    }

    public boolean contem(String chave) {
        return arquivos.containsKey(chave);
    }
}
