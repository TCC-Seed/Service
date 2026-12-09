# Título e horário de início do evento

O evento passa a ter `titulo`, obrigatório, com até 200 caracteres e sem espaços nas pontas, e `horaInicio`, opcional, no formato `HH:mm` e entendido no horário de Brasília. O calendário do app mostra o evento pelo título e, quando houver, pela hora em que começa; a data continua em `dataInicio` e `dataFim`, e a hora de término fica fora do escopo. Os dois campos entram na criação, na edição e na resposta de `/eventos`.

Em bancos novos, o DDL já cria as colunas `titulo VARCHAR(200) NOT NULL` e `hora_inicio TIME`. Bancos existentes recebem a migração manual abaixo, conforme a [ADR 0007](0007-bootstrap-postgres-em-volume-novo.md). Os eventos já gravados ficam com o título "Evento" e sem horário, para que a coluna obrigatória não quebre os dados antigos; o funcionário pode trocar o título depois. A auditoria por triggers registra as colunas novas sem mudança.

```sql
BEGIN;
ALTER TABLE evento ADD COLUMN titulo VARCHAR(200) NOT NULL DEFAULT 'Evento';
ALTER TABLE evento ALTER COLUMN titulo DROP DEFAULT;
ALTER TABLE evento ADD COLUMN hora_inicio TIME;
COMMIT;
```

A migração precisa rodar antes da versão nova da aplicação subir: sem a coluna, a leitura de eventos falha.
