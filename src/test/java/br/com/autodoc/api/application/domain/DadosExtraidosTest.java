package br.com.autodoc.api.application.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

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

    // ---------- o cadastro automático ----------

    @Test
    void soONomeDaMaeParaRevisarNaoImpedeOCadastro() {
        assertEquals(List.of(), rg(campo("52998224725"), campo("SSP/SP"), nomeMaeLido()).camposParaRevisarNoCadastroAutomatico(TipoDocumento.RG));
    }

    @Test
    void cpfComPoucaConfiancaPrecisaDeRevisao() {
        DadosExtraidos dados = rg(CampoExtraido.de("52998224725", 80), campo("SSP/SP"), nomeMaeLido());

        assertEquals(List.of("cpf"), dados.camposParaRevisarNoCadastroAutomatico(TipoDocumento.RG));
    }

    @Test
    void nomeDaMaeQueNaoFoiLidoPrecisaDeRevisao() {
        DadosExtraidos dados = rg(campo("52998224725"), campo("SSP/SP"), CampoExtraido.vazio());

        assertEquals(List.of("nomeMae"), dados.camposParaRevisarNoCadastroAutomatico(TipoDocumento.RG));
    }

    @Test
    void validadeNaoLidaSoImpedeOCadastroNaCnh() {
        DadosExtraidos semValidade = rg(campo("52998224725"), campo("SSP/SP"), nomeMaeLido());

        assertEquals(List.of(), semValidade.camposParaRevisarNoCadastroAutomatico(TipoDocumento.RG));
        assertEquals(List.of("dataValidade"), semValidade.camposParaRevisarNoCadastroAutomatico(TipoDocumento.CNH));
    }

    @Test
    void textoMaiorQueAColunaDoBancoPrecisaDeRevisao() {
        DadosExtraidos dados = rg(campo("52998224725"), campo("SECRETARIA/DE/SEGURANCA/PUBLICA"), nomeMaeLido());

        assertEquals(List.of("orgaoEmissor"), dados.camposParaRevisarNoCadastroAutomatico(TipoDocumento.RG));
    }

    // ---------- helpers ----------

    private CampoExtraido campo(String valor) {
        return CampoExtraido.de(valor, 98);
    }

    private CampoExtraido nomeMaeLido() {
        return CampoExtraido.paraRevisar("ANA DA SILVA", 98);
    }

    // Um RG bem lido (sem validade), a não ser pelos campos informados
    private DadosExtraidos rg(CampoExtraido cpf, CampoExtraido orgaoEmissor, CampoExtraido nomeMae) {
        return new DadosExtraidos(campo("MARIA DA SILVA"), cpf, campo("1234567"), orgaoEmissor,
                campo("1990-05-21"), campo("2020-01-01"), CampoExtraido.vazio(), nomeMae, campo("SAO PAULO - SP"));
    }
}
