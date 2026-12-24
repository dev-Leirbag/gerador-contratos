package br.com.autodoc.api.application.service;

import br.com.autodoc.api.adapters.in.web.dto.AdministradorDTO;
import br.com.autodoc.api.adapters.in.web.dto.CadastroEmpresaDTO;
import br.com.autodoc.api.adapters.in.web.dto.TenantDTO;
import br.com.autodoc.api.adapters.in.web.mapper.TenantDTOMapper;
import br.com.autodoc.api.application.domain.Pagina;
import br.com.autodoc.api.application.domain.Perfil;
import br.com.autodoc.api.application.domain.Tenant;
import br.com.autodoc.api.application.domain.Usuario;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.CriptografiaSenhaPort;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;
import br.com.autodoc.api.application.ports.out.UsuarioRepositoryPort;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TenantServiceImplTest {

    TenantRepositoryPort tenantRepositoryPort = mock(TenantRepositoryPort.class);
    UsuarioRepositoryPort usuarioRepositoryPort = mock(UsuarioRepositoryPort.class);
    CriptografiaSenhaPort criptografiaSenhaPort = mock(CriptografiaSenhaPort.class);
    TenantServiceImpl service = new TenantServiceImpl(tenantRepositoryPort, usuarioRepositoryPort,
            criptografiaSenhaPort, Mappers.getMapper(TenantDTOMapper.class));

    // ---------------------------------------------------------------- cadastrar

    @Test
    void cadastraEmpresaNova() {
        when(tenantRepositoryPort.existeCnpj("11222333000181")).thenReturn(false);
        // o mock devolve a mesma empresa que recebeu, como se o banco tivesse salvo
        when(tenantRepositoryPort.salvar(any(Tenant.class))).thenAnswer(chamada -> chamada.getArgument(0));

        TenantDTO resultado = service.cadastrar(dto("11222333000181"));

        assertEquals("Empresa Teste", resultado.getNomeFantasia());
        assertEquals("11222333000181", resultado.getCnpj());

        ArgumentCaptor<Tenant> salvo = ArgumentCaptor.forClass(Tenant.class);
        verify(tenantRepositoryPort).salvar(salvo.capture());
        assertEquals("11222333000181", salvo.getValue().getCnpj());
        assertTrue(salvo.getValue().getAtivo());
    }

    @Test
    void naoCadastraCnpjRepetido() {
        when(tenantRepositoryPort.existeCnpj("11222333000181")).thenReturn(true);

        RegraNegocioException exception = assertThrows(RegraNegocioException.class,
                () -> service.cadastrar(dto("11222333000181")));

        assertEquals("Já existe um CNPJ cadastrado", exception.getMessage());
        verify(tenantRepositoryPort, never()).salvar(any());
    }

    @Test
    void cnpjRepetidoComPontuacaoTambemEPego() {
        // a conferência é feita com o CNPJ já sem pontuação, do jeito que ele fica guardado
        when(tenantRepositoryPort.existeCnpj("11222333000181")).thenReturn(true);

        assertThrows(RegraNegocioException.class, () -> service.cadastrar(dto("11.222.333/0001-81")));

        verify(tenantRepositoryPort, never()).salvar(any());
    }

    // ---------------------------------------------------------------- cadastrarComAdministrador

    @Test
    void criaAEmpresaJaComOPrimeiroAdministrador() {
        when(tenantRepositoryPort.salvar(any(Tenant.class))).thenAnswer(chamada -> {
            Tenant tenant = chamada.getArgument(0);
            tenant.setId(7L);
            return tenant;
        });
        when(usuarioRepositoryPort.salvar(any(Usuario.class))).thenAnswer(chamada -> {
            Usuario usuario = chamada.getArgument(0);
            usuario.setId(30L);
            return usuario;
        });
        when(criptografiaSenhaPort.criptografar("Senha@123")).thenReturn("hash-da-senha");

        CadastroEmpresaDTO resultado = service.cadastrarComAdministrador(cadastro("11222333000181", "fulano@nova.com"));

        assertEquals(7L, resultado.getEmpresa().getId());
        assertEquals(30L, resultado.getAdministrador().getId());
        assertNull(resultado.getAdministrador().getSenha());           // a senha não volta

        ArgumentCaptor<Usuario> salvo = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepositoryPort).salvar(salvo.capture());
        assertEquals(Perfil.ADMIN, salvo.getValue().getPerfil());       // o primeiro usuário é sempre ADMIN
        assertEquals(7L, salvo.getValue().getTenantId());               // e é da empresa nova
        assertEquals("hash-da-senha", salvo.getValue().getSenha());     // com a senha criptografada
    }

    @Test
    void emailRepetidoNaoCriaNemAEmpresa() {
        when(usuarioRepositoryPort.existeEmail("fulano@nova.com")).thenReturn(true);

        RegraNegocioException exception = assertThrows(RegraNegocioException.class,
                () -> service.cadastrarComAdministrador(cadastro("11222333000181", "fulano@nova.com")));

        assertEquals("Já existe um usuário cadastrado com o e-mail informado.", exception.getMessage());
        verify(tenantRepositoryPort, never()).salvar(any());
        verify(usuarioRepositoryPort, never()).salvar(any());
    }

    @Test
    void cnpjRepetidoNaoCriaNemOAdministrador() {
        when(tenantRepositoryPort.existeCnpj("11222333000181")).thenReturn(true);

        assertThrows(RegraNegocioException.class,
                () -> service.cadastrarComAdministrador(cadastro("11.222.333/0001-81", "fulano@nova.com")));

        verify(tenantRepositoryPort, never()).salvar(any());
        verify(usuarioRepositoryPort, never()).salvar(any());
    }

    // ---------------------------------------------------------------- listar

    @Test
    void listaAsEmpresasComOCnpjSoComNumeros() {
        Tenant empresa = new Tenant();
        empresa.setId(3L);
        empresa.setNomeFantasia("Empresa Teste");
        empresa.setCnpj("11.222.333/0001-81");     // o domínio tira a pontuação
        empresa.setAtivo(true);
        when(tenantRepositoryPort.listar(0, 10)).thenReturn(new Pagina<>(List.of(empresa), 0, 10, 1L));

        Pagina<TenantDTO> resultado = service.listar(0, 10);

        assertEquals("Empresa Teste", resultado.itens().get(0).getNomeFantasia());
        assertEquals("11222333000181", resultado.itens().get(0).getCnpj());
        assertEquals(0, resultado.pagina());
        assertEquals(10, resultado.tamanho());
        assertEquals(1L, resultado.total());
    }

    // ---------- helpers ----------

    private TenantDTO dto(String cnpj) {
        TenantDTO d = new TenantDTO();
        d.setNomeFantasia("Empresa Teste");
        d.setCnpj(cnpj);
        d.setAtivo(true);
        return d;
    }

    private CadastroEmpresaDTO cadastro(String cnpj, String emailDoAdmin) {
        AdministradorDTO admin = new AdministradorDTO();
        admin.setNome("Fulano");
        admin.setEmail(emailDoAdmin);
        admin.setSenha("Senha@123");
        return new CadastroEmpresaDTO(dto(cnpj), admin);
    }
}
