package br.com.autodoc.api.adapters.out.persistence.entities;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "tb_tenant")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TenantEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; //Identificador unico da empresa

    @Column( nullable = false)
    private String nomeFantasia; // Nome comercial da empresa

    @Column(length = 14, unique = true, nullable = false)
    private String cnpj; // Cadastro Nacional da Pessoa Jurídica

    @Column(nullable = false)
    @Builder.Default private boolean ativo = true; // Indica se a empresa esta com acesso liberado ou bloqueado

    @CreationTimestamp // o Hibernate preenche ao criar
    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @UpdateTimestamp // o Hibernate atualiza a cada alteração
    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;
}
