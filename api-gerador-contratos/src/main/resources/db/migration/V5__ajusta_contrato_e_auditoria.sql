-- 1. Nomes consistentes com o domínio
ALTER TABLE tb_contrato RENAME COLUMN client_id TO cliente_id;
ALTER TABLE tb_contrato RENAME CONSTRAINT tb_contrato_client_id_fkey TO tb_contrato_cliente_id_fkey;
ALTER INDEX idx_contrato_client_id RENAME TO idx_contrato_cliente_id;

-- 2. Guardar a CHAVE do arquivo (não uma URL pública) e o motivo de erro
ALTER TABLE tb_contrato RENAME COLUMN s3_pdf_url TO chave_pdf;
ALTER TABLE tb_contrato ADD COLUMN motivo_erro VARCHAR(500);

-- 3. Novo ciclo de vida do contrato
ALTER TABLE tb_contrato DROP CONSTRAINT tb_contrato_status_check;
ALTER TABLE tb_contrato ADD CONSTRAINT ck_contrato_status
    CHECK (status IN ('PENDENTE', 'GERANDO', 'GERADO', 'ERRO', 'ASSINADO', 'CANCELADO'));

-- 4. Auditoria
ALTER TABLE tb_usuario  ADD COLUMN criado_em     TIMESTAMP NOT NULL DEFAULT now();
ALTER TABLE tb_cliente  ADD COLUMN criado_em     TIMESTAMP NOT NULL DEFAULT now();
ALTER TABLE tb_contrato ADD COLUMN criado_em     TIMESTAMP NOT NULL DEFAULT now();

ALTER TABLE tb_usuario  ADD COLUMN atualizado_em TIMESTAMP NOT NULL DEFAULT now();
ALTER TABLE tb_cliente  ADD COLUMN atualizado_em TIMESTAMP NOT NULL DEFAULT now();
ALTER TABLE tb_contrato ADD COLUMN atualizado_em TIMESTAMP NOT NULL DEFAULT now();
ALTER TABLE tb_tenant ADD COLUMN atualizado_em TIMESTAMP NOT NULL DEFAULT now();