package br.com.autodoc.api.adapters.out.ocr;

import br.com.autodoc.api.application.domain.CampoExtraido;
import software.amazon.awssdk.services.textract.model.AnalyzeDocumentResponse;
import software.amazon.awssdk.services.textract.model.Block;
import software.amazon.awssdk.services.textract.model.BlockType;
import software.amazon.awssdk.services.textract.model.Relationship;
import software.amazon.awssdk.services.textract.model.RelationshipType;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * O Textract devolve uma lista solta de "blocos". Um bloco QUERY (a pergunta) aponta, por id, para o bloco
 * QUERY_RESULT (a resposta). Aqui viram um mapa: alias da pergunta → resposta com a confiança.
 */
final class RespostasDoTextract {

    private RespostasDoTextract() {}

    static Map<String, CampoExtraido> porAlias(AnalyzeDocumentResponse resposta) {
        Map<String, Block> blocosPorId = resposta.blocks().stream()
                .collect(Collectors.toMap(Block::id, Function.identity(), (primeiro, segundo) -> primeiro));
        Map<String, CampoExtraido> respostas = new HashMap<>();

        for (Block pergunta : resposta.blocks()) {
            if (pergunta.blockType() != BlockType.QUERY || pergunta.query() == null) continue;
            for (Relationship relacao : pergunta.relationships()) {
                if (relacao.type() != RelationshipType.ANSWER) continue;
                for (String id : relacao.ids()) {
                    Block resultado = blocosPorId.get(id);
                    if (resultado != null) {
                        respostas.put(pergunta.query().alias(), CampoExtraido.de(resultado.text(), resultado.confidence()));
                    }
                }
            }
        }
        return respostas;
    }
}
