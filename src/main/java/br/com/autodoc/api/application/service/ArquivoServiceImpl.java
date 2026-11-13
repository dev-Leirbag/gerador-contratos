package br.com.autodoc.api.application.service;

import br.com.autodoc.api.adapters.in.service.ArquivoService;
import br.com.autodoc.api.application.domain.exceptions.RecursoNaoEncontradoException;
import br.com.autodoc.api.application.ports.out.ArmazenamentoArquivoPort;

/**
 * O download pela própria API, usado quando os arquivos ficam no disco local (lá não existe link assinado).
 */
public class ArquivoServiceImpl implements ArquivoService {

    private final ArmazenamentoArquivoPort armazenamentoArquivoPort;

    public ArquivoServiceImpl(ArmazenamentoArquivoPort armazenamentoArquivoPort) {
        this.armazenamentoArquivoPort = armazenamentoArquivoPort;
    }

    @Override
    public byte[] baixar(String chave, Long tenantId) {
        // Repare no "/" depois do id: sem ele, a empresa 1 abriria os arquivos da empresa 10
        // ("tenants/10/..." também começa com "tenants/1")
        boolean ehDaMinhaEmpresa = chave.startsWith("tenants/" + tenantId + "/");
        if (!ehDaMinhaEmpresa || chave.contains("..")) {
            throw new RecursoNaoEncontradoException("Arquivo não encontrado");   // 404, como nos outros casos
        }
        return armazenamentoArquivoPort.ler(chave);
    }
}
