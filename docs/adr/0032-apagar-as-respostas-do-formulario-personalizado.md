# Apagar as respostas do formulário personalizado

Depois da primeira resposta, as perguntas de um formulário personalizado não mudam ([ADR 0021](0021-ciclo-de-vida-de-formularios-personalizados.md)): trocar uma pergunta, o tipo ou a ordem devolve 409. Para corrigir uma pergunta de um formulário já respondido, o funcionário pode apagar todas as respostas.

`DELETE /funcionario/formularios-personalizados/{id}/respostas` apaga de vez as respostas de todos os estudantes do formulário, e os itens de cada resposta saem junto (`ON DELETE CASCADE`). Devolve 204, também quando o formulário já não tinha respostas. Sem respostas, as perguntas voltam a poder ser alteradas e os estudantes voltam a poder responder.

Qualquer funcionário da IES do formulário pode apagar, como pode editar e encerrar: o formulário é da IES, não de quem o criou. Formulário de outra IES, inexistente ou chamada de quem não é funcionário devolvem 404, como as outras rotas de respostas do funcionário. A exclusão é registrada na auditoria com o funcionário que apagou.

Não há como desfazer. O front pede confirmação antes de chamar a rota.
