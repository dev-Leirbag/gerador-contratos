package br.com.autodoc.api.adapters.out.persistence.entities;

import br.com.autodoc.api.application.domain.Perfil;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "tb_usuario")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UsuarioEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String senha;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 50)
    private Perfil perfil;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @CreationTimestamp // o Hibernate preenche ao criar
    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @UpdateTimestamp // o Hibernate atualiza a cada alteração
    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;
}
