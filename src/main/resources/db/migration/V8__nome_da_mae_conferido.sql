-- O cliente cadastrado direto do documento nasce com o nome da mãe a conferir (o OCR erra esse campo).
-- Os que já existem foram digitados ou conferidos por uma pessoa: por isso o padrão é TRUE.
ALTER TABLE tb_cliente ADD COLUMN nome_mae_conferido BOOLEAN NOT NULL DEFAULT TRUE;
