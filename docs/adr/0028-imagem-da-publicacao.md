# Imagem da publicação

A publicação pode ter uma imagem, que o funcionário envia do celular. O app reduz a foto antes de enviar, e a API guarda os bytes no banco, na tabela `IMAGEM_PUBLICACAO`, uma por publicação. A tabela é separada da `PUBLICACAO` por dois motivos: a lista do feed não carrega os bytes, e a auditoria por triggers, que grava a linha inteira das tabelas listadas, não recebe a imagem. A imagem não vai para o disco porque o disco do Heroku é apagado a cada deploy.

- `PUT /publicacoes/{id}/imagem`: corpo com os bytes e `Content-Type` `image/jpeg`, `image/png` ou `image/webp`, até 2 MB. Só o funcionário da IES da publicação. Os primeiros bytes precisam bater com o tipo declarado; SVG e outros formatos são recusados, para a API nunca servir conteúdo ativo. Envia de novo para trocar. Responde 204.
- `DELETE /publicacoes/{id}/imagem`: tira a imagem. Só o funcionário da IES. Responde 204.
- `GET /publicacoes/{id}/imagem`: devolve os bytes para o estudante ou o funcionário da IES, com `Cache-Control: private, max-age=31536000` e `nosniff`; 404 quando não há imagem.
- As respostas de `/publicacoes` ganham `imagemVersao`: o instante da última troca em milissegundos, ou `null` sem imagem. O app pede a imagem com `?v=` nessa versão, então o cache longo nunca mostra uma imagem antiga.

Excluir a publicação exclui a imagem (`ON DELETE CASCADE`).

Em bancos novos, o DDL já cria a tabela. Bancos existentes recebem a migração manual abaixo, conforme a [ADR 0007](0007-bootstrap-postgres-em-volume-novo.md). Ela só cria a tabela e não toca nos dados.

```sql
BEGIN;
CREATE TABLE imagem_publicacao
(
    id_publicacao INTEGER     NOT NULL,
    tipo          VARCHAR(20) NOT NULL,
    conteudo      BYTEA       NOT NULL,
    atualizada_em TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT pk_imagem_publicacao PRIMARY KEY (id_publicacao),
    CONSTRAINT fk_imagem_publicacao_publicacao FOREIGN KEY (id_publicacao)
        REFERENCES publicacao (id) ON DELETE CASCADE
);
COMMIT;
```

A migração precisa rodar antes da versão nova da aplicação subir: sem a tabela, a leitura de publicações falha.
