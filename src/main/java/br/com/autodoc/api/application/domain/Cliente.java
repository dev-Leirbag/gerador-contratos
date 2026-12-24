package br.com.autodoc.api.application.domain;

import br.com.autodoc.api.application.domain.exceptions.RegraNegocioException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;

public class Cliente {

    public static final int MAIORIDADE = 18;

    private Long id;
    private String nomeCompleto;
    private String cpf;
    private String rg;
    private String orgaoEmissor;
    private LocalDate dataEmissao;
    private LocalDate dataValidade;
    private LocalDate dataNascimento;
    private String nomeMae;
    private String naturalidade;
    private Long tenantId;
    // Só é false no cadastro automático pelo documento, até alguém conferir
    private boolean nomeMaeConferido = true;

    public Cliente() {
    }

    public Cliente(Long id, String nomeCompleto, String cpf, String rg, String orgaoEmissor, LocalDate dataEmissao, LocalDate dataValidade, LocalDate dataNascimento, String nomeMae, String naturalidade, Long tenantId) {
        this.id = id;
        this.nomeCompleto = nomeCompleto;
        this.cpf = cpf;
        this.rg = rg;
        this.orgaoEmissor = orgaoEmissor;
        this.dataEmissao = dataEmissao;
        this.dataValidade = dataValidade;
        this.dataNascimento = dataNascimento;
        this.nomeMae = nomeMae;
        this.naturalidade = naturalidade;
        this.tenantId = tenantId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNomeCompleto() {
        return nomeCompleto;
    }

    public void setNomeCompleto(String nomeCompleto) {
        this.nomeCompleto = nomeCompleto;
    }

    public String getCpf() {
        return cpf;
    }

    public void setCpf(String cpf) {
        this.cpf = (cpf == null) ? null : cpf.replaceAll("\\D", "");
    }

    public String getRg() {
        return rg;
    }

    public void setRg(String rg) {
        this.rg = rg;
    }

    public String getOrgaoEmissor() {
        return orgaoEmissor;
    }

    public void setOrgaoEmissor(String orgaoEmissor) {
        this.orgaoEmissor = orgaoEmissor;
    }

    public LocalDate getDataEmissao() {
        return dataEmissao;
    }

    public void setDataEmissao(LocalDate dataEmissao) {
        this.dataEmissao = dataEmissao;
    }

    public LocalDate getDataValidade() {
        return dataValidade;
    }

    public void setDataValidade(LocalDate dataValidade) {
        this.dataValidade = dataValidade;
    }

    public LocalDate getDataNascimento() {
        return dataNascimento;
    }

    public void setDataNascimento(LocalDate dataNascimento) {
        this.dataNascimento = dataNascimento;
    }

    public String getNomeMae() {
        return nomeMae;
    }

    public void setNomeMae(String nomeMae) {
        this.nomeMae = nomeMae;
    }

    public String getNaturalidade() {
        return naturalidade;
    }

    public void setNaturalidade(String naturalidade) {
        this.naturalidade = naturalidade;
    }

    public Long getTenantId() {
        return tenantId;
    }

    public void setTenantId(Long tenantId) {
        this.tenantId = tenantId;
    }

    public boolean isNomeMaeConferido() {
        return nomeMaeConferido;
    }

    public void setNomeMaeConferido(boolean nomeMaeConferido) {
        this.nomeMaeConferido = nomeMaeConferido;
    }

    // Metodos

    // Recebe o nome certo: o mesmo que foi lido ou o corrigido
    public void conferirNomeMae(String nomeConferido) {
        nomeMae = nomeConferido;
        nomeMaeConferido = true;
    }

    public int idade (Clock clock) {
        return Period.between(dataNascimento, LocalDate.now((clock))).getYears();
    }

    public boolean isMaiorDeIdade (Clock clock) {
        return idade(clock) >= MAIORIDADE;
    }

    // Sem validade (o RG), o documento vale. Com validade (a CNH), não pode estar vencido.
    public boolean isDocumentoValido(Clock clock){
        return dataValidade == null || !dataValidade.isBefore(LocalDate.now(clock));
    }

    public void validarParaContrato(Clock clock){
        if (!isMaiorDeIdade((clock))) throw new RegraNegocioException("O cliente precisa ser maior de idade");
        if (!isDocumentoValido(clock)) throw new RegraNegocioException("O documento do cliente está vencido");
        if (!nomeMaeConferido) throw new RegraNegocioException("Confira o nome da mãe do cliente antes de gerar o contrato");
    }
}
