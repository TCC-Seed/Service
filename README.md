<div align="center">

# TCC Seed — Service

[![Java](https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Docker](https://img.shields.io/badge/Docker-2496ED?style=for-the-badge&logo=docker&logoColor=white)](https://www.docker.com/)
</div>

API REST responsável pela coleta, armazenamento e análise de dados sobre humor, hábitos e saúde geral de estudantes universitários, com autenticação via **JWT** e persistência via **JPA/Hibernate**.

---

## Sobre o Projeto

O ambiente universitário contemporâneo tem apresentado um aumento significativo nos casos relacionados a problemas de saúde entre estudantes, incluindo questões de saúde mental, sedentarismo, estresse acadêmico e hábitos prejudiciais ao bem-estar. Esses fatores impactam diretamente o desempenho estudantil e evidenciam a necessidade de mecanismos eficazes de monitoramento e intervenção.

Este serviço é o **back-end** de um aplicativo mobile voltado à coleta e análise de dados sobre o humor, hábitos e saúde geral dentro de instituições de ensino superior (IES). A proposta busca auxiliar o direcionamento de políticas institucionais de promoção à saúde, além de oferecer aos estudantes meios de buscar ajuda dentro da IES.

Este projeto foi desenvolvido como **Trabalho de Conclusão de Curso (TCC)**.

---

## Funcionalidades

- Exposição de endpoints REST para coleta e consulta de dados de saúde, humor e hábitos
- Autenticação e autorização via **JWT**
- Persistência de dados via **Spring Data JPA** sobre banco **PostgreSQL**
- Documentação interativa dos endpoints via **Swagger / OpenAPI**
- Ambiente de desenvolvimento totalmente containerizado com **Docker Compose**, incluindo hot reload
- Pipeline de **CI/CD** para build e publicação automática da imagem Docker a cada push na `main`

---

## Tecnologias Utilizadas

| Camada                  | Tecnologia                    |
| ------------------------ | ------------------------------ |
| Linguagem                | Java 21                        |
| Framework                | Spring Boot                    |
| Segurança / Autenticação | Spring Security + JWT          |
| Persistência             | Spring Data JPA (Hibernate)    |
| Banco de Dados           | PostgreSQL                     |
| Documentação da API      | SpringDoc OpenAPI (Swagger UI) |
| Build                    | Maven                          |
| Containerização          | Docker + Docker Compose        |
| CI/CD                    | GitHub Actions                 |

---

## Como Executar

### Pré-requisitos

- [Docker](https://www.docker.com/) e Docker Compose
- Make *(opcional, mas recomendado)*

### Configuração

Copie o arquivo de exemplo de variáveis de ambiente e ajuste os valores conforme necessário. No Compose, a aplicação conecta como `app_backend`; defina `SPRING_DATASOURCE_PASSWORD` para a senha dessa role. Defina também `JWT_SECRET` com pelo menos 32 bytes aleatórios (por exemplo, usando `openssl rand -base64 32`):

```bash
cp .example.env .env
```

### Executando com Docker Compose

Subindo tudo em primeiro plano, com build e logs em tempo real:

```bash
make run
```

Ou, sem o Makefile:

```bash
docker compose up --build
```

O PostgreSQL executa `db/pessoais/DDL.sql`, `db/pessoais/ROLE.sql` e `db/pessoais/triggers.sql` automaticamente ao inicializar um volume de dados novo. Os scripts não são reaplicados a um volume já inicializado, para preservar os dados existentes.

O `ROLE.sql` usa o comando `\getenv` do `psql` para ler `SPRING_DATASOURCE_PASSWORD`
diretamente do ambiente e rejeita senha ausente ou vazia. Não é necessário um arquivo
shell intermediário. Execute esse arquivo pelo `psql`, pois ele contém metacomandos
do cliente, conforme a [documentação do PostgreSQL](https://www.postgresql.org/docs/17/app-psql.html).

### Inicializando um volume PostgreSQL existente

Se o volume `postgres-data` já existir sem o schema pessoal (tipos, domínio e tabelas), atualize primeiro o `.env` com uma senha em `SPRING_DATASOURCE_PASSWORD`. Depois execute o DDL e a role uma única vez:

```bash
docker compose up -d postgres
docker compose exec -T postgres sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" -f /docker-entrypoint-initdb.d/01-DDL.sql'
docker compose exec -T postgres sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" -f /docker-entrypoint-initdb.d/02-ROLE.sql'
docker compose exec -T postgres sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" --single-transaction -f /docker-entrypoint-initdb.d/03-triggers.sql'
docker compose up -d app
```

Se o volume já estiver inicializado e a role `app_backend` tiver sido criada antes
das permissões para todas as tabelas de negócio, aplique a migração de permissões
como DBA. Isso inclui `publicacao` e `categoria_publicacao`, usadas pelas rotas de
publicação:

```bash
docker compose exec -T postgres sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" -f /opt/seed-db/migrations/0007-schema-da-aplicacao.sql'
```

A migração pode ser reaplicada: a coluna de vínculo é criada apenas se faltar e as
permissões são concedidas de forma idempotente.

O DDL não é idempotente; não o execute novamente se algum dos tipos, domínio ou tabelas já existir. O processo não apaga nem recria o volume.

### Outros comandos disponíveis (Makefile)

```bash
make up        # sobe os containers em background
make down      # para e remove os containers (mantém dados do banco)
make build     # reconstrói as imagens
make restart   # reinicia os containers
make clean     # remove containers e volumes (reseta o banco de dados)
```

### Acessando a aplicação

| Recurso           | URL                                            |
| ------------------ | ----------------------------------------------- |
| API                 | http://localhost:8080                          |
| Swagger UI          | http://localhost:8080/swagger-ui/index.html    |
| OpenAPI (JSON)      | http://localhost:8080/v3/api-docs              |

---

## CI/CD

A cada push na branch `main`, uma pipeline do **GitHub Actions** realiza o build da imagem Docker (multi-stage, otimizada para produção) e publica automaticamente no Docker Hub, com as tags `latest` e o hash do commit correspondente.

---


<div align="center">
Feito com <3 na <strong>Universidade de Brasília</strong>
</div>


## Controle de IES

`GET /IES` é público para selecionar a instituição no cadastro. As demais rotas exigem o cookie de autenticação `seed_cookie` obtido no login.
Os dados institucionais são `id`, `nome` (obrigatório, até 200 caracteres) e
`regiaoAdministrativa` (opcional, até 100 caracteres). Nome não é identificador único.

| Método e rota | Permissão e resultado |
| --- | --- |
| `GET /IES?pagina=0&tamanho=20` | Público; lista paginada com id, nome e regiaoAdministrativa (página começa em 0, tamanho 1–100; padrão 20), sem chave |
| `GET /IES/{id}` | Usuário autenticado; dados institucionais sem chave |
| `PUT /IES/{id}` | Funcionário vinculado; substitui nome e região; retorna 200 |
| `DELETE /IES/{id}` | Funcionário da IES; exclui a instituição, todos os seus estudantes, funcionários e respectivas contas; retorna 204 |
| `GET /IES/{id}/privado` | Funcionário vinculado; dados institucionais e `chaveIes`, sem cache |
| `POST /IES/{id}/chave/renovar` | Funcionário vinculado; troca a chave e retorna os dados privados, sem cache |

A atualização recebe `{"nome":"Universidade Exemplo","regiaoAdministrativa":"Brasília"}`.
A chave tem 256 bits aleatórios e nunca aparece nas respostas públicas, nem é recebida na URL.
A troca da chave impede novos ingressos com a chave antiga, sem remover funcionários já vinculados.
Não há criação de dashboard nesta entrega; futuros endpoints privados devem exigir o mesmo vínculo.

### Cadastro de estudante com uma IES obrigatória

`GET /IES?pagina=0&tamanho=20` não exige login. Cada item de `content` contém somente
`id`, `nome` e `regiaoAdministrativa`, além dos metadados de paginação da resposta.
Escolha o ID e envie em `POST /auth/cadastro/estudante`:

```json
{
  "email": "ana.silva@example.com",
  "username": "ana.silva",
  "senha": "Exemplo@2026",
  "nome": "Ana Silva",
  "matricula": "2026001234",
  "nascimento": "2001-05-14",
  "paisOrigem": "Brasil",
  "iesId": 1,
  "versaoAvisoPrivacidade": "2026-12-01"
}
```

`iesId` é obrigatório, positivo e deve identificar uma IES existente. Não é necessária
a chave privada de funcionário. O estudante não pode criar uma IES nem trocar seu vínculo
nesta etapa. A FK `estudante.ies_id NOT NULL` garante exatamente uma IES por estudante.
O cadastro retorna 201; ID ausente/inválido retorna 400 e IES inexistente retorna 404.
O login continua por username e senha. O vínculo estudantil não concede acesso à chave
privada nem às operações de alteração/exclusão da IES.

### Cadastro de funcionário com IES

`POST /auth/cadastro/funcionario` recebe os campos anteriores e **exatamente uma** das opções:

```json
{
  "email": "funcionario@example.com",
  "username": "funcionario",
  "senha": "exemplo",
  "nome": "Funcionário Exemplo",
  "formacao": "Psicologia",
  "versaoAvisoPrivacidade": "2026-12-01",
  "novaIes": {"nome": "Universidade Exemplo", "regiaoAdministrativa": "Brasília"}
}
```

Para uma instituição existente, substitua `novaIes` por `"iesId": 1, "chaveIes": "chave-compartilhada"`.
A resposta de cadastro mantém id, e-mail, username e tipo; quando cria uma IES,
também retorna a chave em `chaveIes` (nula ao ingressar em IES existente). Guarde
essa chave com segurança e compartilhe-a somente com futuros funcionários. Após o
login, funcionários vinculados podem consultar ou renovar a chave pela rota privada.
Funcionário, nova IES e vínculo são persistidos juntos; falha no vínculo desfaz o cadastro.
Cada funcionário pertence a exatamente uma IES, escolhida no cadastro, através de `funcionario.ies_id NOT NULL`. Não há transferência nem ingresso posterior em outra instituição.
`POST /IES` e `POST /IES/{id}/vinculos` foram removidos. A única criação de IES acontece
em `POST /auth/cadastro/funcionario` com `novaIes`, junto do primeiro funcionário.
Não há endpoint para desvincular o último funcionário ou deixar uma IES sem funcionário.

A exclusão de uma IES remove também as contas de todos os seus estudantes e funcionários, incluindo
quem solicitou a operação. Os JWTs desses usuários deixam de autenticar nas requisições
seguintes, pois as contas não existem mais. A exclusão inteira é revertida se outros dados dependentes
impedirem a operação.

Erros: 400 para dados inválidos ou opções de cadastro incompatíveis; 401 sem autenticação;
403 para chave incorreta ou usuário sem permissão; 404 para IES inexistente;
409 quando dados dependentes impedem a exclusão. Estudantes, mesmo vinculados,
não podem acessar a chave ou alterar a IES.

### Atualização de um banco existente

Para bancos legados, execute apenas as migrações pendentes, em ordem, com a aplicação parada.
A migração `0001-chave-ies.sql` aplica-se ao modelo anterior à FK de funcionário; a consulta
abaixo também é exclusiva desse modelo legado. O bootstrap atualizado já atende volumes novos.
O script preserva os dados, gera chaves para instituições existentes e interrompe a atualização
se encontrar IES sem funcionário. Identifique esses casos com:

```sql
SELECT i.id, i.nome FROM ies i
WHERE NOT EXISTS (
  SELECT 1 FROM usuario_ies v
  JOIN funcionario f ON f.id = v.usuario
  JOIN usuario u ON u.id = f.id AND u.tipo = 'funcionario'
  WHERE v.ies = i.id
);
```

Regularize os vínculos com os funcionários responsáveis antes de repetir o script.
Não confie no `ddl-auto=update` para gerar as chaves ou corrigir vínculos legados.
A criação livre de IES não verifica se o criador representa oficialmente a instituição.


### Testes do controle de IES

```bash
mvn compile
mvn -Dtest=JwtAuthenticationTest,IesServiceTest,FuncionarioCadastroTest,IesControllerTest,UsernameLoginTest,AuthControllerTest test
```

Os testes verificam autorização, chave privada, renovação, validação dos cadastros e contratos HTTP.
Usam mocks por subclasses para permitir execução em ambientes que restringem instrumentação da JVM.
A suíte acima não exige banco; rollback real, concorrência e migração precisam de validação com PostgreSQL.


## Autogestão do estudante

Todas as rotas abaixo usam o JWT do cookie `seed_cookie`, obtido no login. A conta
é selecionada exclusivamente pelo token validado: não há ID de usuário na rota ou
no corpo para escolher outro cadastro. O serviço verifica também se a conta
persistida é de estudante; funcionários recebem 403.

| Método e rota | Comportamento |
| --- | --- |
| `GET /estudante` | Retorna somente os próprios dados, sem credenciais, com `Cache-Control: no-store` |
| `PATCH /estudante` | Edita parcialmente nome, nascimento, gênero, país de origem, e-mail, username e matrícula |
| `PATCH /estudante/senha` | Exige `senhaAtual` e `novaSenha`; retorna 204, limpa o cookie e invalida todos os tokens anteriores |
| `DELETE /estudante` | Exige `senhaAtual`; exclui estudante e usuário, preservando IES e auditoria; retorna 204 e limpa o cookie |

A consulta retorna `id`, `email`, `username`, `nome`, `matricula`, `nascimento`,
`genero`, `paisOrigem` e `iesId`. A IES é fixa. Campos desconhecidos ou protegidos,
como `id`, `iesId`, `tipo`, `token` e `senha`, são rejeitados na edição do cadastro.
Campos ausentes ou nulos no PATCH permanecem inalterados; para gênero, envie
`FEMININO`, `MASCULINO`, `NAO_INFORMAR` ou `OUTRO`. Exemplo de edição:

```json
{"nome":"Ana Silva","matricula":"2026005678","genero":"NAO_INFORMAR"}
```

Troca de senha:

```json
{"senhaAtual":"senha-atual","novaSenha":"nova-senha"}
```

Exclusão da conta (corpo JSON do DELETE):

```json
{"senhaAtual":"senha-atual"}
```

E-mail é normalizado para minúsculas; espaços externos de username, nome,
matrícula e país são removidos. Senhas são preservadas exatamente como informadas
e seguem a política existente, sem tamanho mínimo. Senha atual incorreta retorna
403; falta de autenticação ou token expirado/revogado retorna 401; dados inválidos
retornam 400 e conflitos de unicidade retornam 409. Trocar username não invalida
o token atual, mas os próximos logins usam o novo nome. Trocar a senha renova o UUID
de acesso na mesma transação, exigindo novo login em todos os dispositivos.

As escritas bloqueiam o cadastro durante a transação e identificam o autor antes
das alterações para os triggers de auditoria. A exclusão usa a entidade com herança
JOINED para remover também `usuario`. A migração de auditoria deve estar aplicada.

Testes da funcionalidade:

```bash
mvn compile
mvn -Dtest=EstudanteServiceTest,EstudanteControllerTest,JwtAuthenticationTest test
```

Os testes usam mocks para autorização, edição, senha, exclusão e contratos HTTP;
o bloqueio concorrente, a exclusão JOINED e o rollback real exigem PostgreSQL.

## Autogestão do funcionário

As rotas de `/funcionario` identificam exclusivamente o titular pelo JWT do cookie
`seed_cookie` e verificam seu tipo no banco. Estudantes recebem 403. Não há ID de
usuário na rota ou no corpo para selecionar outra conta.

| Método e rota | Comportamento |
| --- | --- |
| `GET /funcionario` | Consulta os próprios dados: `id`, `email`, `username`, `nome`, `formacao` e `iesId` |
| `PATCH /funcionario` | Edição parcial de `nome`, `formacao`, `email` e `username`; IES fixa |
| `PATCH /funcionario/senha` | Exige `senhaAtual` e `novaSenha`; invalida todos os tokens anteriores e limpa o cookie |
| `DELETE /funcionario` | Exige `senhaAtual`; remove só a própria conta ou, sendo o último funcionário, a IES e todos os estudantes e suas contas |

As respostas não expõem senha, hash, token ou chave privada da IES e usam
`Cache-Control: no-store`. Campos ausentes ou nulos no PATCH não são alterados;
campos desconhecidos ou protegidos, como `id`, `iesId`, `tipo`, `token` e `senha`,
são rejeitados. E-mail é normalizado para minúsculas e espaços externos dos campos
editáveis são removidos. Exemplo:

```json
{"nome":"Ana Silva","formacao":"Psicologia"}
```

Troca de senha e exclusão usam os mesmos formatos JSON da rota de estudante e
retornam 204. Senha atual incorreta retorna 403, autenticação inválida retorna 401,
corpo inválido retorna 400 e conflitos de unicidade ou dependências retornam 409.
Senhas seguem a política existente, sem tamanho mínimo e sem remoção de espaços.

Ao excluir a conta, a aplicação bloqueia primeiro a IES, depois revalida e bloqueia
o funcionário, confere a senha e conta os funcionários ainda vinculados. Cadastros
e exclusões institucionais usam o mesmo bloqueio da IES. Com outros funcionários,
a instituição e seus estudantes são preservados; com apenas o solicitante, todos
os estudantes, suas contas, o funcionário e sua conta e a IES são removidos na mesma
transação. Uma falha desfaz toda a exclusão. O histórico de auditoria permanece com
o solicitante como autor, e tokens de contas removidas deixam de autenticar.

```bash
mvn compile
mvn -Dtest=FuncionarioServiceTest,FuncionarioControllerTest,IesServiceTest,JwtAuthenticationTest test
```

Os testes usam mocks e cobrem autorização, campos protegidos, senha, os dois casos
de exclusão e a ordem dos bloqueios. Concorrência, rollback e exclusão JOINED no
banco precisam ser verificados com PostgreSQL.

## Login por username

`POST /auth/login` recebe exclusivamente o nome de usuário e a senha:

```json
{"username":"funcionario","senha":"exemplo"}
```

O username é obrigatório e único entre estudantes e funcionários, diferencia maiúsculas de
minúsculas e tem os espaços nas extremidades removidos no cadastro e no login.
O e-mail continua obrigatório no cadastro, mas não é usado para autenticar.
Os DTOs de autenticação documentam cada campo e sua obrigatoriedade no Swagger,
incluindo a escolha entre `novaIes` e o par `iesId`/`chaveIes`.

Em bancos existentes, execute `db/pessoais/migrations/0002-username-unico.sql`
antes de iniciar esta versão. O script interrompe a migração caso existam usernames
vazios ou duplicados após remover espaços externos; esses cadastros precisam ser
regularizados. Volumes novos já recebem a restrição no DDL.


### Migração do vínculo obrigatório do funcionário

Com a aplicação parada, aplique as migrações pendentes em ordem e execute
`db/pessoais/migrations/0003-funcionario-ies-obrigatoria.sql` como proprietário do schema
antes de iniciar esta versão. Não reaplique migrações já concluídas. O DDL de volumes novos
já contém `funcionario.ies_id NOT NULL`, sua FK e o índice.

A migração copia o vínculo único de cada funcionário de `usuario_ies` para a nova FK
antes de remover seus registros antigos da tabela intermediária. Os vínculos de estudantes
são preservados; `usuario_ies` deixa de ser fonte de autorização para funcionários.
Esta etapa não cria tabelas novas; a migração 0004 seguinte remove a tabela intermediária após migrar estudantes.
A migração interrompe sem alterar dados quando há funcionário sem IES, com várias IES,
ou IES sem funcionário. Identifique funcionários que precisam de regularização com:

```sql
SELECT f.id, array_agg(v.ies) FILTER (WHERE v.ies IS NOT NULL) AS instituicoes
FROM funcionario f LEFT JOIN usuario_ies v ON v.usuario = f.id
GROUP BY f.id HAVING count(v.ies) <> 1;
```

Defina os vínculos corretos antes de repetir a migração. O `ddl-auto=update` não faz essa
conversão. As regras de criação conjunta e de mínimo de um funcionário são garantidas
pelos fluxos transacionais da aplicação; a FK garante no banco que funcionário não fica sem IES.


### Migração do vínculo obrigatório do estudante

Após a migração 0003, com a aplicação parada, execute como proprietário do schema
`db/pessoais/migrations/0004-estudante-ies-obrigatoria.sql`. Ela move o vínculo único de
cada estudante de `usuario_ies` para `estudante.ies_id NOT NULL`, cria a FK e o índice,
e remove a tabela intermediária já sem uso. Não execute migrações legadas em volumes
novos criados com o DDL atual.

A migração interrompe sem confirmar alterações se um estudante tiver zero ou várias IES,
ou se ainda existirem vínculos de usuários que não sejam estudantes. Os responsáveis devem
regularizar esses casos antes de repetir o script; nenhuma IES é escolhida arbitrariamente.
As associações, entidades e repositório Java de `UsuarioIes` foram removidos. O DDL, os grants
e o script de remoção de tabelas foram ajustados ao modelo com duas FKs obrigatórias.

### Migração de CHAR para VARCHAR

Após a migração 0004, com a aplicação parada, execute como proprietário do schema
`db/pessoais/migrations/0005-char-para-varchar.sql` antes de iniciar esta versão.
Ela converte `ies.regiao_administrativa`, `usuario.username`, `estudante.matricula`
e `estudante.pais_origem` para `VARCHAR`, preservando os limites de 100, 50, 30 e 50
caracteres, respectivamente, além da unicidade e da obrigatoriedade existentes.

A conversão remove os espaços de preenchimento à direita dos valores `CHAR`, conforme
a [documentação do PostgreSQL](https://www.postgresql.org/docs/17/datatype-character.html).
O script executa as alterações em uma única transação. Não dependa de `ddl-auto=update`
para esta migração. Volumes novos já usam `VARCHAR` no DDL e não precisam executar o script.

### Migração do aceite do aviso de privacidade

O cadastro de estudante e de funcionário passa a exigir `versaoAvisoPrivacidade` (data
AAAA-MM-DD do aviso aceito) e grava em `usuario` a versão e a data e hora do aceite, pelo relógio
do servidor (ADR-0013). Contas criadas antes ficam com as duas colunas vazias.

**Ordem obrigatória em um banco existente:** com a aplicação parada, execute o script como
proprietário do schema **antes** de iniciar esta versão. A entidade passa a ler as duas colunas;
sem elas, o login e o cadastro falham.

```bash
docker compose exec -T postgres sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" -f /opt/seed-db/migrations/0008-aceite-do-aviso-de-privacidade.sql'
```

O script pode ser reaplicado: as colunas são criadas apenas se faltarem. Para voltar à versão
anterior, basta subir a imagem anterior; ela ignora as colunas, que podem ficar. Volumes novos já
recebem as colunas no DDL.

## Auditoria de alterações

`auditoria.registro` registra cada `INSERT`, `UPDATE` e `DELETE` das tabelas `ies`,
`usuario`, `estudante` e `funcionario`, incluindo operações em cascata. O histórico
contém tabela, identificador do registro, operação, instante com fuso (`TIMESTAMPTZ`),
identificador de transação, origem, autor e valores anteriores e novos em JSONB.
O instante é o da execução do trigger, não o horário de commit. A exibição usa o
fuso da sessão do DBA.

A tabela e seus índices estão em `db/pessoais/DDL.sql`; a função e todos os triggers
estão em `db/pessoais/triggers.sql`. As permissões estão em `db/pessoais/ROLE.sql`.
Os campos são selecionados explicitamente nos triggers. Senha/hash, token do usuário
e chave de vínculo da IES nunca entram nos snapshots. Alterações apenas nesses campos
também geram eventos, mas não revelam seus valores. Novas tabelas precisam de triggers
na migração correspondente; novas colunas precisam passar pela revisão da lista de
campos permitidos antes de serem incluídas no histórico.

A aplicação informa somente a autoria, na mesma conexão e transação do Hibernate,
por `AuditoriaService`: usuário já autenticado e autorizado, ou `cadastro_publico`.
Ela não insere logs diretamente. Gravações feitas por `app_backend` sem contexto
válido falham. Novos fluxos de escrita devem identificar a autoria antes de persistir;
rotinas de cadastro aninhadas aproveitam o contexto da transação externa.
O contexto termina no commit ou rollback, sem permanecer na conexão reutilizada.
Esse comportamento de `set_config(..., true)` é definido na
[documentação do PostgreSQL](https://www.postgresql.org/docs/17/functions-admin.html).

SQL administrativo deve usar a conta individual do DBA: o log registra a conta
conectada ao banco como origem `banco`. A autoria da aplicação depende da autenticação
Java; quem tiver suas credenciais de banco poderá fornecer esse contexto e não deve
usá-las para administração. O histórico não é uma proteção contra um DBA/superusuário
que deliberadamente altere o banco ou desative os triggers. `TRUNCATE`, consultas,
mudanças de estrutura e tentativas revertidas não fazem parte deste histórico;
`app_backend` não tem permissão de `TRUNCATE`.

Não há endpoints de auditoria. A role da aplicação não pode consultar, inserir,
alterar ou excluir o histórico. O trigger usa uma função `SECURITY DEFINER`, com
`search_path` restrito e execução pública revogada, seguindo as
[orientações do PostgreSQL](https://www.postgresql.org/docs/17/sql-createfunction.html#SQL-CREATEFUNCTION-SECURITY).
Os objetos devem pertencer ao DBA, nunca à role da aplicação. Uma falha na auditoria
cancela a alteração de negócio; rollback também remove o log. A exclusão da conta
do autor não remove nem invalida sua identificação histórica.

### Aplicação em banco existente

Com a aplicação parada e as migrações anteriores já concluídas, execute **uma vez**
como DBA antes de iniciar a nova versão. Atualize o container PostgreSQL para montar
`db/pessoais` em `/opt/seed-db` (o volume de dados é preservado):

```bash
docker compose up -d postgres
docker compose exec -T postgres sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" -f /opt/seed-db/migrations/0006-auditoria.sql'
```

A migração cria apenas a estrutura que falta no banco legado, aplica as restrições
de acesso e inclui `../triggers.sql` com `\ir`, tudo na mesma transação. Execute-a
por arquivo (`-f`), mantendo a estrutura de diretórios; não a envie pela entrada padrão.
Volumes novos executam somente `DDL.sql`, `ROLE.sql` e `triggers.sql`, nessa ordem.
Não execute a migração 0006 nesses volumes nem em bancos onde ela já foi aplicada.
A auditoria não cria histórico retroativo.
Não há limpeza automática; a retenção de dados pessoais deve ser definida antes
de produção. O `db/pessoais/DELETE.sql` remove as tabelas de negócio e também
a tabela de auditoria com todo o histórico, sua função e seu schema, na mesma transação.

Como DBA, consulte, por exemplo:

```sql
SELECT ocorrido_em, tabela, registro_id, operacao, origem, usuario_id, username,
       conta_banco, valores_anteriores, valores_novos
FROM auditoria.registro
ORDER BY id DESC
LIMIT 100;
```

### Validação da auditoria

Em um PostgreSQL 17 **de testes**, com `DDL.sql`, `ROLE.sql` e `triggers.sql` aplicados
(ou atualizado pela migração 0006),
execute como superusuário:

```bash
psql -v ON_ERROR_STOP=1 -d seed_teste -f db/pessoais/tests/auditoria.sql
mvn compile
mvn -Dtest=JwtAuthenticationTest,IesServiceTest,FuncionarioCadastroTest,IesControllerTest,UsernameLoginTest,AuthControllerTest test
```

O SQL verifica cobertura das quatro tabelas, segredos omitidos, autoria, cascatas,
rollback, falha obrigatória sem autoria ou sem auditoria e negação das permissões
da aplicação. Os dados de teste são revertidos; as sequências podem avançar.

## Sessão, proteção CSRF e redefinição de senha

`POST /auth/login` devolve o JWT no cookie `seed_cookie`, com validade de um dia,
`HttpOnly`, `Secure` e `SameSite=Lax`. O filtro confere assinatura, expiração,
role e existência do UUID de acesso no usuário persistido. `POST /auth/logout`
apaga o cookie no navegador; uma cópia do JWT continua válida até expirar, salvo
se a conta for removida ou o UUID de acesso for renovado.

O CSRF permanece habilitado. Em operações que alteram dados, o cliente deve ler
o cookie `XSRF-TOKEN` e enviar o valor no cabeçalho `X-XSRF-TOKEN`. Esse cookie
é acessível pelo cliente de propósito; o cookie de autenticação continua
`HttpOnly`. Chamadas cross-origin aceitam somente a origem configurada em
`FRONTEND_URL`, com credenciais habilitadas.

`POST /auth/forgot-password` devolve a mesma mensagem exista ou não uma conta
para o e-mail informado. O fluxo fica desabilitado por padrão e requer
`PASSWORD_RESET_EMAIL_ENABLED=true` e configuração SMTP. O sistema gera um token
aleatório, envia o link por e-mail e persiste somente o hash SHA-256. O token é de
uso único, tem validade configurável por `PASSWORD_RESET_TOKEN_VALIDITY_MINUTES`
(30 minutos por padrão) e a nova senha exige 8 a 72 caracteres. Redefinição bem
sucedida troca a senha, rotaciona o UUID de acesso e invalida sessões anteriores.
Tokens expirados e tokens usados há mais de sete dias são removidos diariamente.
Solicitar um novo link invalida tokens de redefinição ainda ativos. Se a recuperação
estiver desabilitada, as rotas retornam 503. A troca autenticada de senha exige a
senha atual, mas não aplica o limite 8–72 da redefinição.

O cadastro inicial de estudante exige idade mínima de 18 anos. A idade é
calculada com o relógio de `America/Sao_Paulo`; a regra não se aplica ao cadastro
de funcionário. A edição posterior do campo `nascimento` não repete essa validação.
O aviso de privacidade é obrigatório nos dois cadastros e sua versão deve ser
informada em `versaoAvisoPrivacidade` com o padrão textual `AAAA-MM-DD`. O código
verifica a forma dos dígitos, não valida que o valor seja uma data de calendário.

## Eventos

As rotas `/eventos` exigem autenticação. Estudantes e funcionários podem listar e
consultar eventos associados à sua IES; a listagem aceita filtro opcional por
categoria. Apenas funcionários criam, editam ou excluem eventos. A criação associa
o evento à IES do funcionário. Na edição, o funcionário precisa pertencer a uma
IES já associada ao evento; a associação resultante deve incluir sua IES e conter
somente IES existentes, podendo compartilhar o evento com outras instituições.

`dataInicio` é obrigatória, `dataFim`, `link` e `descricao` são opcionais. O DDL
impõe que a data final não seja anterior à inicial; o DTO não valida essa relação
antes da persistência. Categorias devem ser informadas como lista, que pode estar
vazia; cada item tem até 100 caracteres. Itens nulos ou em branco são rejeitados,
espaços externos são removidos e repetidos são consolidados.

## Publicações

Publicações são visíveis a estudantes e funcionários da mesma IES do funcionário
autor. Somente funcionários criam publicações; qualquer funcionário da IES do
autor pode editar ou excluir. A listagem aceita filtro opcional por categoria.
Categorias são rótulos da publicação, sem endpoints próprios; a lista enviada em
uma edição substitui a anterior. A lista é obrigatória e não aceita itens nulos
ou vazios, mas pode ser vazia. O schema exige título de até 200 caracteres e data
de publicação; a descrição é opcional. Categorias aceitam até 100 caracteres no
banco. O DTO não valida presença/tamanho de título, data ou tamanho da categoria,
de forma que violações podem ocorrer somente ao persistir.

## Formulários personalizados

Funcionários criam, consultam, editam e excluem formulários da própria IES.
Estudantes da mesma IES consultam os formulários e enviam tentativas; funcionários
consultam respostas de formulários da sua IES. A lista de formulários do funcionário,
a consulta de respostas e a busca no banco de perguntas são paginadas, com índice
inicial zero e tamanho entre 1 e 100; a lista de formulários do estudante não é paginada.

Cada formulário exige título de até 100 caracteres e lista não vazia de perguntas.
Os enunciados são aparados e comparados
sem diferenciar maiúsculas de minúsculas; perguntas iguais são reutilizadas entre
formulários, sem alterar o enunciado já persistido. Um formulário não aceita
perguntas duplicadas pela mesma normalização. Se já houver respostas, o conjunto
de perguntas fica imutável, embora o título possa mudar. Excluir o formulário
remove as respostas dependentes.

O banco de perguntas é compartilhado entre IES: qualquer funcionário autenticado
pode pesquisar perguntas criadas/reutilizadas por outros formulários. A pergunta
não tem rota de edição ou exclusão independente.

Cada envio cria uma tentativa independente e pode conter zero ou mais respostas.
Uma tentativa pode ficar incompleta. Não se pode repetir pergunta nem responder
uma pergunta que não pertença ao formulário. A edição substitui todos os itens e
atualiza a data; o estudante só lista, altera e remove as próprias tentativas.
O resumo do estudante usa sua tentativa mais recente e indica não respondido,
incompleto ou preenchido. Uma resposta conta como preenchida quando não é nula
nem vazia após remover espaços externos.

## Formulário base

Estudantes criam, consultam, editam e excluem apenas as próprias respostas. O
servidor define titular e data; a edição substitui respostas booleanas e anotação,
sem permitir alterar titular ou data. São 14 campos booleanos obrigatórios e uma
anotação opcional, limitada a 5.000 caracteres. Não há unicidade por estudante e
data.

Funcionários consultam registros apenas da própria IES. A consulta permite filtro
inclusivo por data inicial/final, ordenação ascendente ou descendente por data e
ID, paginação de 1 a 100 itens e seleção dos campos booleanos. Anotações podem ser
consultadas por rota própria. A identidade retornada é um UUID pseudônimo e as
respostas não incluem dados pessoais do estudante.

## Migrações de banco existentes

As migrações são scripts SQL manuais; não existe executor automático nem tabela
de controle de versão de migrações. Para banco legado, confirme o estado do schema
e aplique apenas scripts pendentes, com a aplicação parada, como proprietário do
schema/DBA. Prefixos iguais não definem precedência: existem duas migrações `0008`.
Considere os nomes completos e os pré-requisitos de cada arquivo:

| Arquivo | Objetivo |
| --- | --- |
| `0001-chave-ies.sql` | Chaves de vínculo nas IES existentes |
| `0002-username-unico.sql` | Username obrigatório e único |
| `0003-funcionario-ies-obrigatoria.sql` | FK obrigatória de IES no funcionário |
| `0004-estudante-ies-obrigatoria.sql` | FK obrigatória de IES no estudante; remoção da tabela de vínculo antiga |
| `0005-char-para-varchar.sql` | Conversão de colunas `CHAR` para `VARCHAR` |
| `0006-auditoria.sql` | Schema, tabela e triggers de auditoria |
| `0007-schema-da-aplicacao.sql` | Schema e permissões para a role da aplicação |
| `0008-aceite-do-aviso-de-privacidade.sql` | Colunas do aceite em `usuario` |
| `0008-formulario-personalizado-ies-tentativas.sql` | IES dos formulários, banco de perguntas e tentativas independentes |
| `0009-indice-data-formulario-base.sql` | Índice de consulta do formulário base |

Os scripts `0001` a `0006` dependem da sequência de migração do modelo legado;
`0007` corrige schema/permissões e os scripts posteriores tratam as alterações
específicas indicadas. Leia o arquivo integral e verifique pré-condições antes de
executar: algumas migrações abortam se dados legados não puderem ser associados
sem ambiguidade. Volumes novos usam o DDL atual e não devem receber migrações
legadas por rotina.
