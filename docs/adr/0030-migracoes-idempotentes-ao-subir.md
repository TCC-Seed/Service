# Migrações idempotentes aplicadas ao subir a aplicação

Até aqui, cada mudança de schema num banco existente era aplicada à mão, com a aplicação parada, antes de publicar a versão nova ([ADR 0007](0007-bootstrap-postgres-em-volume-novo.md)). Em produção, o Heroku publica a `main` sozinho: um merge sem a migração aplicada antes deixava a versão nova consultando tabelas e colunas que ainda não existiam.

A partir desta decisão, as mudanças que só acrescentam (tabela nova, coluna nova) ficam em `src/main/resources/db/migracoes-idempotentes.sql`, e a aplicação roda esse script ao subir, antes de atender requisições (`repository/MigracoesIdempotentes`). Todo comando do script usa `IF NOT EXISTS`, então rodar de novo não muda nada; o script não apaga nem altera dados. Ele só roda em PostgreSQL e num banco que já tem o schema do Seed (a tabela `usuario`): nos testes com H2 e num banco vazio, como o do CI, o bean não faz nada; banco novo continua sendo criado pelo `db/DDL.sql`.

O usuário de conexão já é o proprietário dos objetos do schema (comentário do `application.properties`), então tem permissão para criar a tabela e as colunas.

O script começa com o que estava pendente em produção: a tabela `imagem_publicacao` ([ADR 0028](0028-imagem-da-publicacao.md)) e as colunas `prazo` e `encerrado_em` de `formulario_personalizado` ([ADR 0029](0029-prazo-e-encerramento-do-formulario-personalizado.md)). Com isso, essas duas migrações não precisam mais ser rodadas à mão. O `db/DDL.sql` continua sendo a fonte do schema de um banco novo, e cada mudança que só acrescenta vai para os dois arquivos.

Mudanças que convertem ou apagam dados (trocar tipo de coluna, remover coluna, preencher valores) continuam manuais, como na ADR 0007, porque não são seguras de repetir a cada subida.
