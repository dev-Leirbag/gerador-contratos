package br.com.autodoc.api.adapters.out.ocr;

import software.amazon.awssdk.services.textract.model.AnalyzeDocumentResponse;
import software.amazon.awssdk.services.textract.model.Block;
import software.amazon.awssdk.services.textract.model.BlockType;
import software.amazon.awssdk.services.textract.model.RelationshipType;

import java.util.ArrayList;
import java.util.List;

/**
 * Monta, no código, os "blocos" que o Textract devolve. Assim os testes não chamam a AWS (nem gastam crédito).
 */
final class BlocosDoTextract {

    private final List<Block> blocos = new ArrayList<>();
    private int contador = 0;

    // Uma linha de texto na posição (topo, esquerda) da página, de 0 a 1
    BlocosDoTextract linha(String texto, float topo, float esquerda) {
        blocos.add(Block.builder()
                .id("linha-" + contador++)
                .blockType(BlockType.LINE)
                .text(texto)
                .confidence(99f)
                .geometry(g -> g.boundingBox(b -> b.top(topo).left(esquerda).width(0.3f).height(0.02f)))
                .build());
        return this;
    }

    // Uma resposta de Consulta: o bloco QUERY (com o alias) aponta para o bloco QUERY_RESULT
    BlocosDoTextract resposta(String alias, String texto, float confianca) {
        String idResposta = "resposta-" + contador++;
        blocos.add(Block.builder()
                .id(idResposta)
                .blockType(BlockType.QUERY_RESULT)
                .text(texto)
                .confidence(confianca)
                .build());
        blocos.add(Block.builder()
                .id("pergunta-" + contador++)
                .blockType(BlockType.QUERY)
                .query(q -> q.alias(alias).text("?"))
                .relationships(r -> r.type(RelationshipType.ANSWER).ids(idResposta))
                .build());
        return this;
    }

    // Linhas de enchimento: um documento legível tem bem mais de 5 linhas
    BlocosDoTextract linhasDeEnchimento(int quantidade) {
        for (int i = 0; i < quantidade; i++) {
            linha("TEXTO QUALQUER " + i, 0.90f + i * 0.001f, 0.80f);
        }
        return this;
    }

    List<Block> linhas() {
        return blocos.stream().filter(b -> b.blockType() == BlockType.LINE).toList();
    }

    AnalyzeDocumentResponse resposta() {
        return AnalyzeDocumentResponse.builder().blocks(blocos).build();
    }
}
