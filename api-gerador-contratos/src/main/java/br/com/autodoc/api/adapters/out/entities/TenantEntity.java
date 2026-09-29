package br.com.autodoc.api.adapters.out.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "tb_tenant")
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TenantEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; //Identificador unico da empresa
    private String nomeFantasia; // Nome comercial da empresa
    private String cnpj; // Cadastro Nacional da Pessoa Jurídica
    private Boolean ativo; // Indica se a empresa esta com acesso liberado no sistema

}
