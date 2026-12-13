CREATE TABLE IF NOT EXISTS imagem_publicacao
(
    id_publicacao INTEGER     NOT NULL,
    tipo          VARCHAR(20) NOT NULL,
    conteudo      BYTEA       NOT NULL,
    atualizada_em TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT pk_imagem_publicacao PRIMARY KEY (id_publicacao),
    CONSTRAINT fk_imagem_publicacao_publicacao FOREIGN KEY (id_publicacao)
        REFERENCES publicacao (id) ON DELETE CASCADE
);

ALTER TABLE formulario_personalizado ADD COLUMN IF NOT EXISTS prazo DATE;

ALTER TABLE formulario_personalizado ADD COLUMN IF NOT EXISTS encerrado_em TIMESTAMP;
