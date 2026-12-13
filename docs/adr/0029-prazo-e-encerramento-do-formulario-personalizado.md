# Prazo e encerramento do formulário personalizado

O formulário personalizado passa a ter um fim. O funcionário pode informar um prazo, o último dia (horário de Brasília) em que o formulário aceita respostas, ao criar ou ao editar; o prazo não pode ser uma data passada, a não ser que já fosse o prazo salvo. A qualquer momento, `POST /funcionario/formularios-personalizados/{id}/encerrar` encerra o formulário de vez e guarda a hora em `encerradoEm`; chamar de novo não muda nada.

O formulário aceita respostas enquanto não foi encerrado e o prazo, se houver, não passou. Fora disso, o estudante continua vendo o formulário e as próprias respostas, mas enviar, editar ou excluir uma resposta devolve 409. As respostas de formulário (detalhe e listas, do funcionário e do estudante) trazem `prazo`, `encerradoEm` e `aceitaRespostas`.

Isso complementa a [ADR 0021](0021-ciclo-de-vida-de-formularios-personalizados.md): as tentativas continuam independentes, agora só enquanto o formulário está aberto.

Em bancos novos, o DDL já cria as colunas. Bancos existentes recebem a migração manual abaixo, conforme a [ADR 0007](0007-bootstrap-postgres-em-volume-novo.md). Os formulários já gravados ficam sem prazo e abertos.

```sql
BEGIN;
ALTER TABLE formulario_personalizado ADD COLUMN prazo DATE;
ALTER TABLE formulario_personalizado ADD COLUMN encerrado_em TIMESTAMP;
COMMIT;
```

A migração precisa rodar antes da versão nova da aplicação subir: sem as colunas, a leitura de formulários falha.
