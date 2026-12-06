# Autogestão do cadastro do estudante

O estudante pode consultar, editar e excluir exclusivamente seu próprio cadastro. As operações em `/estudante` identificam o titular pelo token de acesso validado, sem receber um identificador de usuário para selecionar a conta; o tipo estudante também é verificado nos dados persistidos. Funcionários não têm acesso a essas operações.

A edição parcial permite alterar nome, nascimento, gênero, país de origem, e-mail, username e matrícula, preservando as restrições de unicidade existentes. A IES permanece fixa, conforme a decisão de vínculo único obrigatório. A idade mínima de 18 anos é verificada no cadastro inicial, mas não é revalidada quando a data de nascimento é editada. Senhas, hashes, tokens e a chave privada da IES não são expostos nas respostas.

A troca de senha ocorre separadamente em `PATCH /estudante/senha` e exige a senha atual e a nova senha. A exclusão definitiva em `DELETE /estudante` também exige a senha atual, remove o estudante e sua conta de usuário, preserva a IES e o histórico de auditoria e limpa o cookie de autenticação. As alterações são auditadas com a identidade do titular antes da modificação dos dados.

Ao trocar a senha, a identidade de acesso referenciada pelos tokens é renovada na mesma transação. Todos os tokens anteriores, inclusive o da sessão atual, deixam de autenticar; o cookie é limpo e um novo login é obrigatório.
