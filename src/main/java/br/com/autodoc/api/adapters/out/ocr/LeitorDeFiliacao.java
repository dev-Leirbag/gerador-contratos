package br.com.autodoc.api.adapters.out.ocr;

import br.com.autodoc.api.application.domain.CampoExtraido;
import software.amazon.awssdk.services.textract.model.Block;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * No RG, a FILIAÇÃO tem dois nomes, um embaixo do outro: o primeiro é o pai e o segundo é a mãe.
 * As Consultas do Textract não entendem essa regra (no spike, todas erraram), então o nome da mãe é lido
 * pela POSIÇÃO: as linhas abaixo do rótulo FILIAÇÃO e acima de DATA NASCIMENTO, na mesma coluna.
 * Cada linha do Textract tem a posição na página (top e left, de 0 a 1).
 */
final class LeitorDeFiliacao {

    private static final float MESMA_COLUNA = 0.02f;   // 2% da largura da página

    private LeitorDeFiliacao() {}

    // O nome da mãe vai SEMPRE para revisão: a confiança não basta para esse campo
    static CampoExtraido nomeDaMae(List<Block> linhas) {
        Optional<Block> rotulo = primeiraQueComeca(linhas, "FILIA");
        if (rotulo.isEmpty()) return CampoExtraido.vazio();

        float topoDoRotulo = topo(rotulo.get());
        float limite = primeiraQueComeca(linhas, "DATA NASC").map(LeitorDeFiliacao::topo).orElse(1f);
        float coluna = esquerda(rotulo.get());

        List<Block> nomes = linhas.stream()
                .filter(linha -> topo(linha) > topoDoRotulo && topo(linha) < limite)
                .filter(linha -> Math.abs(esquerda(linha) - coluna) < MESMA_COLUNA)
                .sorted(Comparator.comparing(LeitorDeFiliacao::topo))
                .toList();

        if (nomes.size() < 2) return CampoExtraido.vazio();   // só um nome: não dá para saber se é a mãe
        Block mae = nomes.get(1);
        return CampoExtraido.paraRevisar(Normalizador.textoDeNome(mae.text()), mae.confidence());
    }

    private static Optional<Block> primeiraQueComeca(List<Block> linhas, String inicio) {
        return linhas.stream().filter(linha -> semAcento(linha.text()).startsWith(inicio)).findFirst();
    }

    private static float topo(Block linha) {
        return linha.geometry().boundingBox().top();
    }

    private static float esquerda(Block linha) {
        return linha.geometry().boundingBox().left();
    }

    private static String semAcento(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toUpperCase(Locale.ROOT);
    }
}
