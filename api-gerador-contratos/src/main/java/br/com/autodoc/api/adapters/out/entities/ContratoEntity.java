package br.com.autodoc.api.adapters.out.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "tb_contrato")
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Data
public class ContratoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String tipoContrato;
    private String status;
    private String s3PdfUrl;
    private Long clientId;
    private Long tenantId;

}
