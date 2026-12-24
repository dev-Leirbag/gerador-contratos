-- O RG não tem data de validade: a coluna passa a aceitar vazio
ALTER TABLE tb_cliente ALTER COLUMN data_validade DROP NOT NULL;
