package br.com.autodoc.api.adapters.out.persistence.entity;

import br.com.autodoc.api.application.domain.StatusContrato;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "tb_contrato")
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Getter
@Setter
public class ContratoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tipo_contrato", nullable = false, length = 100)
    private String tipoContrato;

    @Enumerated(EnumType.STRING) // grava o texto "GERADO", e não o número 2
    @Column(nullable = false, length = 50)
    private StatusContrato status;

    @Column(name = "chave_pdf")
    private String chavePdf;

    @Column(name = "motivo_erro", length = 500)
    private String motivoErro;

    @Column(name = "cliente_id", nullable = false)
    private Long clienteId;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "chave_pdf_assinado", length = 500)
    private String chavePdfAssinado;

    @Column(name = "hash_pdf_original", length = 64)
    private String hashPdfOriginal;

    @Column(name = "hash_pdf_assinado", length = 64)
    private String hashPdfAssinado;

    @Column(name = "assinado_em")
    private LocalDateTime assinadoEm;

    @Column(name = "assinado_por")
    private Long assinadoPor;

    @CreationTimestamp // o Hibernate preenche ao criar
    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @UpdateTimestamp // o Hibernate atualiza a cada alteração
    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

}
