package br.com.autodoc.api.adapters.out.pdf;

import br.com.autodoc.api.application.domain.Cliente;
import br.com.autodoc.api.application.domain.Contrato;
import br.com.autodoc.api.application.domain.Tenant;
import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;
import br.com.autodoc.api.application.ports.out.GeradorPdfPort;
import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gera o PDF do contrato a partir de um modelo .jrxml, um por tipo de contrato:
 * o tipo PRESTACAO_SERVICO usa o arquivo templates/contratos/prestacao_servico.jrxml.
 */
@Component
public class JasperPdfAdapter implements GeradorPdfPort {

    private static final String PASTA_DOS_MODELOS = "templates/contratos/";

    // Compilar um modelo é lento; preencher é rápido. Por isso cada modelo é compilado uma vez só.
    private final Map<String, JasperReport> modelosCompilados = new ConcurrentHashMap<>();
    private final Clock clock;

    public JasperPdfAdapter(Clock clock) {
        this.clock = clock;
    }

    @Override
    public byte[] gerar(Contrato contrato, Cliente cliente, Tenant tenant) {
        JasperReport modelo = modelosCompilados.computeIfAbsent(contrato.getTipoContrato(), this::compilar);

        Map<String, Object> campos = new HashMap<>();
        campos.put("NOME_CLIENTE", cliente.getNomeCompleto());
        campos.put("CPF_CLIENTE", Formatador.cpf(cliente.getCpf()));
        campos.put("RG_CLIENTE", cliente.getRg());
        campos.put("ORGAO_EMISSOR", cliente.getOrgaoEmissor());
        campos.put("NATURALIDADE", cliente.getNaturalidade());
        campos.put("EMPRESA", tenant.getNomeFantasia());
        campos.put("CNPJ_EMPRESA", Formatador.cnpj(tenant.getCnpj()));
        campos.put("DATA_CONTRATO", Formatador.dataPorExtenso(LocalDate.now(clock)));

        try {
            JasperPrint preenchido = JasperFillManager.fillReport(modelo, campos, new JREmptyDataSource());
            return JasperExportManager.exportReportToPdf(preenchido);
        } catch (JRException e) {     // o Jasper lança uma exceção "checked": convertemos para uma comum
            throw new IllegalStateException("Falha ao gerar o PDF do contrato " + contrato.getId(), e);
        }
    }

    @Override
    public boolean temModelo(String tipoContrato) {
        return tipoContrato != null && getClass().getClassLoader().getResource(caminhoDoModelo(tipoContrato)) != null;
    }

    private static String caminhoDoModelo(String tipoContrato) {
        return PASTA_DOS_MODELOS + tipoContrato.toLowerCase(Locale.ROOT) + ".jrxml";
    }

    // Visível no pacote para o teste conferir que cada modelo é compilado uma vez só
    JasperReport compilar(String tipoContrato) {
        String caminho = caminhoDoModelo(tipoContrato);
        try (InputStream arquivo = getClass().getClassLoader().getResourceAsStream(caminho)) {
            if (arquivo == null) {
                throw new RegraNegocioException("Não existe modelo para o tipo de contrato " + tipoContrato);
            }
            return JasperCompileManager.compileReport(arquivo);
        } catch (IOException | JRException e) {
            throw new IllegalStateException("Falha ao compilar o modelo " + tipoContrato, e);
        }
    }
}
