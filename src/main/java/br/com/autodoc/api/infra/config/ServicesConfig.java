package br.com.autodoc.api.infra.config;

import br.com.autodoc.api.adapters.in.service.ArquivoService;
import br.com.autodoc.api.adapters.in.service.AutenticacaoService;
import br.com.autodoc.api.adapters.in.service.ClienteService;
import br.com.autodoc.api.adapters.in.service.ContratoService;
import br.com.autodoc.api.adapters.in.service.DocumentoService;
import br.com.autodoc.api.adapters.in.service.GeracaoContratoService;
import br.com.autodoc.api.adapters.in.service.TenantService;
import br.com.autodoc.api.adapters.in.service.UsuarioService;
import br.com.autodoc.api.adapters.in.web.mapper.ClienteDTOMapper;
import br.com.autodoc.api.adapters.in.web.mapper.ContratoDTOMapper;
import br.com.autodoc.api.adapters.in.web.mapper.TenantDTOMapper;
import br.com.autodoc.api.adapters.in.web.mapper.UsuarioDTOMapper;
import br.com.autodoc.api.application.ports.out.ArmazenamentoArquivoPort;
import br.com.autodoc.api.application.ports.out.ClienteRepositoryPort;
import br.com.autodoc.api.application.ports.out.CriptografiaSenhaPort;
import br.com.autodoc.api.application.ports.out.ExtracaoDocumentoPort;
import br.com.autodoc.api.application.ports.out.FilaDeGeracaoPort;
import br.com.autodoc.api.application.ports.out.GeradorPdfPort;
import br.com.autodoc.api.application.ports.out.GeradorTokenPort;
import br.com.autodoc.api.application.ports.out.ContratoRepositoryPort;
import br.com.autodoc.api.application.ports.out.TenantRepositoryPort;
import br.com.autodoc.api.application.ports.out.UsuarioRepositoryPort;
import br.com.autodoc.api.application.service.ArquivoServiceImpl;
import br.com.autodoc.api.application.service.AutenticacaoServiceImpl;
import br.com.autodoc.api.application.service.ClienteServiceImpl;
import br.com.autodoc.api.application.service.ContratoServiceImpl;
import br.com.autodoc.api.application.service.DocumentoServiceImpl;
import br.com.autodoc.api.application.service.GeracaoContratoServiceImpl;
import br.com.autodoc.api.application.service.LimiteDeExtracoes;
import br.com.autodoc.api.application.service.TenantServiceImpl;
import br.com.autodoc.api.application.service.UsuarioServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class ServicesConfig {

    @Bean
    Clock clock() {
        return Clock.system(ZoneId.of("America/Sao_Paulo"));
    }

    @Bean
    ClienteService clienteService(ClienteRepositoryPort clienteRepositoryPort, TenantRepositoryPort tenantRepositoryPort, ClienteDTOMapper clienteDTOMapper){
        return new ClienteServiceImpl(clienteRepositoryPort, tenantRepositoryPort, clienteDTOMapper);
    }

    @Bean
    TenantService tenantService(TenantRepositoryPort tenantRepositoryPort, UsuarioRepositoryPort usuarioRepositoryPort,
                                CriptografiaSenhaPort criptografiaSenhaPort, TenantDTOMapper tenantDTOMapper){
        return new TenantServiceImpl(tenantRepositoryPort, usuarioRepositoryPort, criptografiaSenhaPort, tenantDTOMapper);
    }

    @Bean
    ContratoService contratoService (ContratoRepositoryPort contratoRepositoryPort, ClienteRepositoryPort clienteRepositoryPort, TenantRepositoryPort tenantRepositoryPort,
                                    UsuarioRepositoryPort usuarioRepositoryPort, GeradorPdfPort geradorPdfPort, ArmazenamentoArquivoPort armazenamentoArquivoPort,
                                    Clock clock, ContratoDTOMapper contratoDTOMapper){
        return new ContratoServiceImpl(contratoRepositoryPort, clienteRepositoryPort, tenantRepositoryPort, usuarioRepositoryPort,
                geradorPdfPort, armazenamentoArquivoPort, clock, contratoDTOMapper);
    }

    @Bean
    GeracaoContratoService geracaoContratoService(ContratoRepositoryPort contratoRepositoryPort, ClienteRepositoryPort clienteRepositoryPort,
                                                  TenantRepositoryPort tenantRepositoryPort, GeradorPdfPort geradorPdfPort,
                                                  ArmazenamentoArquivoPort armazenamentoArquivoPort, FilaDeGeracaoPort filaDeGeracaoPort, Clock clock,
                                                  ContratoDTOMapper contratoDTOMapper){
        return new GeracaoContratoServiceImpl(contratoRepositoryPort, clienteRepositoryPort, tenantRepositoryPort,
                geradorPdfPort, armazenamentoArquivoPort, filaDeGeracaoPort, clock, contratoDTOMapper);
    }

    // O limite é criado junto com o service: ele guarda a contagem de leituras do dia
    @Bean
    DocumentoService documentoService(ExtracaoDocumentoPort extracaoDocumentoPort, Clock clock, ClienteRepositoryPort clienteRepositoryPort,
                                      TenantRepositoryPort tenantRepositoryPort, ClienteDTOMapper clienteDTOMapper){
        return new DocumentoServiceImpl(extracaoDocumentoPort, new LimiteDeExtracoes(clock),
                clienteRepositoryPort, tenantRepositoryPort, clienteDTOMapper);
    }

    @Bean
    ArquivoService arquivoService(ArmazenamentoArquivoPort armazenamentoArquivoPort){
        return new ArquivoServiceImpl(armazenamentoArquivoPort);
    }

    @Bean
    UsuarioService usuarioService(UsuarioRepositoryPort usuarioRepositoryPort, TenantRepositoryPort tenantRepositoryPort, CriptografiaSenhaPort criptografiaSenhaPort, UsuarioDTOMapper usuarioDTOMapper){
        return new UsuarioServiceImpl(usuarioRepositoryPort, tenantRepositoryPort, criptografiaSenhaPort, usuarioDTOMapper);
    }

    @Bean
    AutenticacaoService autenticacaoService(UsuarioRepositoryPort usuarioRepositoryPort, TenantRepositoryPort tenantRepositoryPort, CriptografiaSenhaPort criptografiaSenhaPort, GeradorTokenPort geradorTokenPort){
        return new AutenticacaoServiceImpl(usuarioRepositoryPort, tenantRepositoryPort, criptografiaSenhaPort, geradorTokenPort);
    }
}
