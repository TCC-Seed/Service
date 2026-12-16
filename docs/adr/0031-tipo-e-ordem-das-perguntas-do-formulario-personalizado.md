# Tipo e ordem das perguntas do formulário personalizado

Cada pergunta de um formulário personalizado tem um tipo: `TEXTO`, resposta livre, ou `ESCALA`, resposta de 1 a 5. O tipo fica no vínculo entre o formulário e a pergunta (`formulario_pergunta.tipo`), e não no enunciado, porque os enunciados são reaproveitados entre formulários ([ADR 0021](0021-ciclo-de-vida-de-formularios-personalizados.md)): o mesmo texto pode ser livre num formulário e de escala em outro. No pedido, o tipo é opcional; ausente ou nulo, vale `TEXTO`. As respostas das perguntas trazem o tipo.

Numa pergunta de escala, a resposta só pode ser de "1" a "5" (espaços externos são removidos); qualquer outro valor não vazio devolve 400. Resposta vazia continua permitida, como nas perguntas de texto.

O vínculo também guarda a posição da pergunta (`formulario_pergunta.posicao`), e as perguntas voltam na ordem em que foram enviadas. Antes, voltavam pela ordem do identificador da pergunta, e uma pergunta reaproveitada de um formulário antigo subia para o começo. Os vínculos gravados antes desta decisão ficam sem posição e com o tipo `TEXTO`, e seguem pela ordem do identificador, depois dos que têm posição.

Trocar o tipo ou a ordem conta como alterar as perguntas: depois da primeira resposta, devolve 409, como trocar uma pergunta.

As duas colunas entram no `db/DDL.sql` e no script de migrações aplicado ao subir ([ADR 0030](0030-migracoes-idempotentes-ao-subir.md)), sem migração manual.
