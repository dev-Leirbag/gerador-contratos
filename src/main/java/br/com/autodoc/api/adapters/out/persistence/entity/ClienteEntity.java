package br.com.autodoc.api.adapters.out.persistence.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "tb_cliente")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ClienteEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nomeCompleto;

    @Column(length = 11, nullable = false)
    private String cpf;

    @Column(nullable = false, length = 20)
    private String rg;

    @Column(nullable = false, length = 20)
    private String orgaoEmissor;

    @Column(nullable = false)
    private LocalDate dataEmissao;

    @Column     // opcional: o RG não tem validade
    private LocalDate dataValidade;

    @Column(nullable = false)
    private LocalDate dataNascimento;

    @Column(nullable = false)
    private String nomeMae;

    @Column(name = "nome_mae_conferido", nullable = false)
    private boolean nomeMaeConferido;

    @Column(nullable = false, length = 100)
    private String naturalidade;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @CreationTimestamp // o Hibernate preenche ao criar
    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @UpdateTimestamp // o Hibernate atualiza a cada alteração
    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;
}
