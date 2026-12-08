# Aviso de senha alterada, conflito por campo e consulta da exclusão

A troca de senha em `/estudante/senha` e `/funcionario/senha` publica um evento que, depois do commit, envia ao titular um e-mail de aviso com a data e a hora da troca no horário de Brasília e o endereço de "Esqueci a senha" do front. O aviso não leva link com token: quem não reconhece a troca recupera o acesso pelo fluxo da [redefinição de senha por link](0020-redefinicao-de-senha-por-link.md). O envio é assíncrono e usa o mesmo executor e a mesma condição de e-mail habilitado da redefinição; uma falha é registrada no log, com o endereço do titular ocultado, e não desfaz a troca.

Na edição do próprio cadastro, e-mail, username e matrícula já usados por outra conta retornam 409 com o campo em `errors`, para a tela apontar onde está o problema. A verificação ocorre antes de alterar a entidade; a restrição de unicidade do banco continua como última barreira e mantém o 409 genérico em caso de corrida.

`GET /funcionario/exclusao` informa se o titular é o último funcionário da IES e quantos estudantes seriam apagados com ela, conforme a regra da [exclusão do último funcionário](0015-exclusao-do-ultimo-funcionario-da-ies.md). A rota devolve só esses dois valores, sem dados pessoais, e é uma prévia: a exclusão continua decidindo na própria transação, com a IES bloqueada.
