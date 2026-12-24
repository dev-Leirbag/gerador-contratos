-- O registro da assinatura: quem, quando e as impressões digitais (SHA-256) dos arquivos
ALTER TABLE tb_contrato
    ADD COLUMN chave_pdf_assinado VARCHAR(500),
    ADD COLUMN hash_pdf_original  VARCHAR(64),
    ADD COLUMN hash_pdf_assinado  VARCHAR(64),
    ADD COLUMN assinado_em        TIMESTAMP,
    ADD COLUMN assinado_por       BIGINT REFERENCES tb_usuario (id);
