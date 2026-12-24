package br.com.autodoc.api.fluxo;

import br.com.autodoc.api.TesteIntegracaoBase;
import br.com.autodoc.api.adapters.in.service.ClienteService;
import br.com.autodoc.api.adapters.in.service.ContratoService;
import br.com.autodoc.api.adapters.in.service.GeracaoContratoService;
import br.com.autodoc.api.adapters.in.service.TenantService;
import br.com.autodoc.api.adapters.in.service.UsuarioService;
import br.com.autodoc.api.adapters.in.web.dto.ClienteDTO;
import br.com.autodoc.api.adapters.in.web.dto.ContratoDTO;
import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;
import br.com.autodoc.api.adapters.in.web.dto.UsuarioDTO;
import br.com.autodoc.api.application.domain.Perfil;
import br.com.autodoc.api.application.domain.StatusContrato;
import br.com.autodoc.api.application.domain.VersaoPdf;
import br.com.autodoc.api.application.ports.out.ArmazenamentoArquivoPort;
import br.com.autodoc.api.adapters.out.armazenamento.DiscoLocalArmazenamentoAdapter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.http.MediaType.APPLICATION_PDF;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * O fluxo sem AWS: com app.storage.provider=local, o PDF vai para uma pasta temporária e o download
 * passa pelo GET /arquivos, só para a empresa dona do contrato.
 */
@AutoConfigureMockMvc
@Transactional       // desfaz os dados no fim de cada teste (o CNPJ é UNIQUE)
class ArmazenamentoLocalFluxoTest extends TesteIntegracaoBase {

    static final Path PASTA = criarPastaTemporaria();

    // Troca o armazenamento falso (provider nenhum) pelo disco de verdade, numa pasta temporária
    @DynamicPropertySource
    static void armazenamentoLocal(DynamicPropertyRegistry registry) {
        registry.add("app.storage.provider", () -> "local");
        registry.add("app.storage.local.pasta", PASTA::toString);
    }

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ArmazenamentoArquivoPort armazenamentoArquivoPort;

    @Autowired
    TenantService tenantService;

    @Autowired
    UsuarioService usuarioService;

    @Autowired
    ClienteService clienteService;

    @Autowired
    ContratoService contratoService;

    @Autowired
    GeracaoContratoService geracaoContratoService;

    @Test
    void oPdfVaiParaODiscoEOLinkBaixaPelaApi() throws Exception {
        Long empresaId = tenantService.cadastrar(novaEmpresa("11222333000181")).getId();
        ContratoDTO contrato = contratoGerado(empresaId);

        // o link vai como URI, do jeito que o front recebe: o get(String) codificaria o "%" de novo
        String link = geracaoContratoService.baixar(contrato.getId(), VersaoPdf.ORIGINAL, empresaId).url();

        assertInstanceOf(DiscoLocalArmazenamentoAdapter.class, armazenamentoArquivoPort);
        assertTrue(Files.exists(PASTA.resolve("tenants/" + empresaId + "/contratos/" + contrato.getId() + ".pdf")));
        byte[] pdf = mockMvc.perform(get(URI.create(link)).with(usuarioDa(empresaId)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();
        assertEquals("%PDF", new String(pdf, 0, 4));
    }

    @Test
    void outraEmpresaNaoBaixaOPdf() throws Exception {
        Long empresaA = tenantService.cadastrar(novaEmpresa("11222333000181")).getId();
        Long empresaB = tenantService.cadastrar(novaEmpresa("11444777000161")).getId();
        ContratoDTO contrato = contratoGerado(empresaA);

        String link = geracaoContratoService.baixar(contrato.getId(), VersaoPdf.ORIGINAL, empresaA).url();

        mockMvc.perform(get(URI.create(link)).with(usuarioDa(empresaB)))
                .andExpect(status().isNotFound());
    }

    @Test
    void assinaComOPdfDigitalizadoEBaixaAsDuasVersoes() throws Exception {
        Long empresaId = tenantService.cadastrar(novaEmpresa("11222333000181")).getId();
        Long anaId = usuarioService.cadastrar(ana(), empresaId).getId();
        ContratoDTO contrato = contratoGerado(empresaId);
        byte[] pdfAssinado = "%PDF-1.7 o contrato digitalizado, com a assinatura".getBytes();
        RequestPostProcessor ana = jwt()
                .jwt(token -> token.subject(anaId.toString()).claim("tenantId", empresaId))
                .authorities(new SimpleGrantedAuthority("ROLE_OPERADOR"));

        // antes de assinar, só existe o original
        mockMvc.perform(get("/contratos/{id}/download?versao=assinado", contrato.getId()).with(ana))
                .andExpect(status().isUnprocessableEntity());

        mockMvc.perform(multipart("/contratos/{id}/assinar", contrato.getId())
                        .file(new MockMultipartFile("arquivo", pdfAssinado)).with(ana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSINADO"))
                .andExpect(jsonPath("$.assinadoPor").value("Ana"))
                .andExpect(jsonPath("$.assinadoEm").isNotEmpty())
                .andExpect(jsonPath("$.hashPdfAssinado").doesNotExist());      // o hash fica só no banco

        String linkAssinado = geracaoContratoService.baixar(contrato.getId(), VersaoPdf.ASSINADO, empresaId).url();
        String linkOriginal = geracaoContratoService.baixar(contrato.getId(), VersaoPdf.ORIGINAL, empresaId).url();
        assertArrayEquals(pdfAssinado, baixar(linkAssinado, ana));
        assertFalse(Arrays.equals(pdfAssinado, baixar(linkOriginal, ana)));     // o original não foi trocado

        // um segundo envio é recusado e não troca a prova
        mockMvc.perform(multipart("/contratos/{id}/assinar", contrato.getId())
                        .file(new MockMultipartFile("arquivo", "%PDF-1.7 outro".getBytes())).with(ana))
                .andExpect(status().isUnprocessableEntity());
        assertArrayEquals(pdfAssinado, baixar(linkAssinado, ana));
    }

    // ---------- helpers ----------

    private byte[] baixar(String link, RequestPostProcessor usuario) throws Exception {
        return mockMvc.perform(get(URI.create(link)).with(usuario))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
    }

    private UsuarioDTO ana() {
        UsuarioDTO usuario = new UsuarioDTO();
        usuario.setNome("Ana");
        usuario.setEmail("ana@empresa.com");
        usuario.setSenha("senha-da-ana");
        usuario.setPerfil(Perfil.OPERADOR);
        return usuario;
    }

    private ContratoDTO contratoGerado(Long empresaId) {
        Long clienteId = clienteService.cadastrar(clienteAdulto(), empresaId).getId();
        ContratoDTO novo = new ContratoDTO();
        novo.setTipoContrato("PRESTACAO_SERVICO");
        novo.setClienteId(clienteId);
        ContratoDTO contrato = contratoService.criar(novo, empresaId);

        geracaoContratoService.gerar(contrato.getId(), empresaId);
        ContratoDTO gerado = contratoService.buscarPorId(contrato.getId(), empresaId);
        assertEquals(StatusContrato.GERADO, gerado.getStatus());
        return gerado;
    }

    private RequestPostProcessor usuarioDa(Long empresaId) {
        return jwt().jwt(token -> token.claim("tenantId", empresaId))
                .authorities(new SimpleGrantedAuthority("ROLE_OPERADOR"));
    }

    private TenantDTO novaEmpresa(String cnpj) {
        TenantDTO t = new TenantDTO();
        t.setNomeFantasia("Empresa Teste");
        t.setCnpj(cnpj);
        t.setAtivo(true);
        return t;
    }

    private ClienteDTO clienteAdulto() {
        ClienteDTO c = new ClienteDTO();
        c.setNomeCompleto("Maria da Silva");
        c.setCpf("52998224725");
        c.setRg("1234567");
        c.setOrgaoEmissor("SSP");
        c.setDataNascimento(LocalDate.now().minusYears(30));
        c.setDataEmissao(LocalDate.now().minusYears(2));
        c.setDataValidade(LocalDate.now().plusYears(8));
        c.setNomeMae("Ana da Silva");
        c.setNaturalidade("São Paulo");
        return c;
    }

    private static Path criarPastaTemporaria() {
        try {
            Path pasta = Files.createTempDirectory("contratos-teste");
            pasta.toFile().deleteOnExit();
            return pasta;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
