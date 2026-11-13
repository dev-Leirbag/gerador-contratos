package br.com.autodoc.api.application.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DadosExtraidosTest {

    @Test
    void combinaAFrenteComOVersoCampoACampo() {
        CampoExtraido vazio = CampoExtraido.vazio();
        // no RG, o nome fica na frente e o CPF no verso
        DadosExtraidos frente = new DadosExtraidos(CampoExtraido.de("MARIA", 95), vazio, vazio, vazio,
                vazio, vazio, vazio, vazio, vazio);
        DadosExtraidos verso = new DadosExtraidos(vazio, CampoExtraido.de("52998224725", 98), vazio, vazio,
                vazio, vazio, vazio, vazio, vazio);

        DadosExtraidos juntos = frente.combinar(verso);

        assertEquals("MARIA", juntos.nomeCompleto().valor());
        assertEquals("52998224725", juntos.cpf().valor());
    }
}
