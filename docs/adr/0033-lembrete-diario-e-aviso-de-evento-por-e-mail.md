# Lembrete diário e aviso de evento por e-mail

O Service manda dois e-mails novos, pelo mesmo envio da redefinição de senha: só funcionam com `PASSWORD_RESET_EMAIL_ENABLED=true` e o SMTP configurado. Com o e-mail desligado, nada é enviado e o resto do sistema segue igual.

**Lembrete diário.** Todo dia ao meio-dia, no horário de Brasília, o estudante que ainda não fez o registro do dia recebe um e-mail curto com o link para o registro. "Registro do dia" é um formulário base com `data_preenchimento` igual à data de hoje em Brasília. O estudante pode desligar o lembrete em Minha conta: `PATCH /estudante` com `lembreteDiario`, e `GET /estudante` devolve o valor. Fica em `estudante.lembrete_diario`, ligado por padrão, também para quem já tinha conta. O horário pode ser trocado por `app.lembrete-diario.cron` (padrão `0 0 12 * * *`).

**Aviso de evento.** Quando um funcionário cria um evento, os estudantes e os outros funcionários da IES do evento recebem um e-mail com o título, a data, o horário, o link e a descrição (cortada em 500 caracteres), e um botão para o calendário. Quem criou não recebe. O envio só começa depois que o evento é gravado e corre em segundo plano, sem atrasar a resposta. Editar o evento não manda outro e-mail. O aviso não respeita o interruptor do lembrete: são avisos da IES, como os comunicados, e o interruptor fala só do lembrete diário.

Falha no envio para uma pessoa fica no log, sem o endereço, e não impede os outros envios. Os dois e-mails usam o mesmo modelo visual da redefinição de senha.

A coluna nova entra no `db/DDL.sql` e no script de migrações aplicado ao subir ([ADR 0030](0030-migracoes-idempotentes-ao-subir.md)).
