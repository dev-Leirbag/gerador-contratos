package br.com.autodoc.api.adapters.in.controller;

import br.com.autodoc.api.TesteIntegracaoBase;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Percorre a API de verdade (controller → service → mapper → banco), autenticado como ADMIN
 * de uma empresa: a empresa vem da claim "tenantId" do token, como no login de verdade.
 *
 * O login em si (gerar e validar o token) é testado no AutenticacaoTest. Aqui o jwt() do
 * spring-security-test entrega um usuário já autenticado, para o teste focar no fluxo da API.
 */
@AutoConfigureMockMvc
@Transactional   // desfaz os dados no fim do teste (o CNPJ da empresa é UNIQUE)
class ApiHttpIntegracaoTest extends TesteIntegracaoBase {

    @Autowired
    MockMvc mockMvc;

    @Test
    void percorreOFluxoDeUmContratoPelaApi() throws Exception {
        // 1. cadastra duas empresas
        String empresaA = cadastraEmpresa("Empresa A", "11222333000181");
        String empresaB = cadastraEmpresa("Empresa B", "11444777000161");

        // 2. cadastra um usuário na empresa A: a resposta nunca devolve a senha
        mockMvc.perform(post("/usuarios").with(comoAdminDa(empresaA))
                        .contentType(APPLICATION_JSON)
                        .content("""
                                { "nome": "Ana", "email": "ana@teste.com", "senha": "Senha@123", "perfil": "ADMIN" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("ana@teste.com"))
                .andExpect(jsonPath("$.senha").doesNotExist());

        // 3. cadastra um cliente na empresa A
        MvcResult cliente = mockMvc.perform(post("/clientes").with(comoAdminDa(empresaA))
                        .contentType(APPLICATION_JSON)
                        .content("""
                                { "nomeCompleto": "Maria da Silva", "cpf": "529.982.247-25", "rg": "1234567",
                                  "orgaoEmissor": "SSP", "dataEmissao": "2020-01-01", "dataValidade": "2099-01-01",
                                  "dataNascimento": "1990-05-21", "nomeMae": "Ana da Silva", "naturalidade": "São Paulo" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cpf").value("52998224725"))   // o CPF é guardado só com números
                .andReturn();
        String clienteId = idDe(cliente);

        // 4. cria um contrato para o cliente: nasce PENDENTE
        MvcResult contrato = mockMvc.perform(post("/contratos").with(comoAdminDa(empresaA))
                        .contentType(APPLICATION_JSON)
                        .content("{ \"tipoContrato\": \"PRESTACAO_SERVICO\", \"clienteId\": " + clienteId + " }"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE"))
                .andReturn();
        String contratoId = idDe(contrato);

        // 5. a empresa A enxerga o contrato na lista; a empresa B não
        mockMvc.perform(get("/contratos").with(comoAdminDa(empresaA)).param("status", "PENDENTE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.itens[0].id").value(Integer.parseInt(contratoId)));

        mockMvc.perform(get("/contratos").with(comoAdminDa(empresaB)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));

        // 6. cancela o contrato
        mockMvc.perform(post("/contratos/" + contratoId + "/cancelar").with(comoAdminDa(empresaA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADO"));

        // 7. a busca por id e a listagem de clientes também funcionam
        mockMvc.perform(get("/contratos/" + contratoId).with(comoAdminDa(empresaA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADO"));

        mockMvc.perform(get("/clientes").with(comoAdminDa(empresaA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.itens[0].nomeCompleto").value("Maria da Silva"));
    }

    // ---------- helpers ----------

    // Um ADMIN da empresa informada, já autenticado (sem passar pelo login): a empresa vai na claim tenantId
    private RequestPostProcessor comoAdminDa(String empresaId) {
        return jwt().jwt(token -> token.claim("tenantId", Long.valueOf(empresaId)))
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    // Quem opera a plataforma: só ele cadastra empresas, que não dependem do tenant
    private RequestPostProcessor comoSuperAdmin() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"));
    }

    private String cadastraEmpresa(String nomeFantasia, String cnpj) throws Exception {
        MvcResult resultado = mockMvc.perform(post("/tenants").with(comoSuperAdmin())
                        .contentType(APPLICATION_JSON)
                        .content("""
                                { "empresa": { "nomeFantasia": "%s", "cnpj": "%s", "ativo": true },
                                  "administrador": { "nome": "Admin", "email": "admin-%s@teste.com", "senha": "Senha@123" } }
                                """.formatted(nomeFantasia, cnpj, cnpj)))
                .andExpect(status().isCreated())
                .andReturn();
        Number id = JsonPath.read(resultado.getResponse().getContentAsString(), "$.empresa.id");
        return String.valueOf(id);
    }

    // Lê o campo "id" do JSON da resposta
    private String idDe(MvcResult resultado) throws Exception {
        Number id = JsonPath.read(resultado.getResponse().getContentAsString(), "$.id");
        return String.valueOf(id);
    }
}
