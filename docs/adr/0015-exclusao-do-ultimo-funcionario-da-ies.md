# Exclusão do último funcionário da IES

A autogestão em `/funcionario` usa a identidade do token validado para permitir acesso somente ao próprio cadastro, seguindo as regras de `/estudante`: edição parcial, IES fixa, troca de senha separada com senha atual e invalidação dos tokens anteriores, e exclusão da conta mediante senha atual.

Se houver outros funcionários vinculados, excluir a própria conta preserva a IES e os demais usuários. Se o titular for o último funcionário, a exclusão também remove a IES e todos os estudantes vinculados, incluindo suas contas de usuário. Essa regra preserva a exigência de que uma IES existente tenha pelo menos um funcionário, em vez de deixar uma instituição sem responsável ou impedir a exclusão da conta.

A determinação do último funcionário e a exclusão devem ocorrer na mesma transação, coordenadas com cadastros e exclusões concorrentes pelo bloqueio da IES. Uma falha desfaz toda a operação. Com mais de um funcionário, só a conta solicitante é excluída e estudantes permanecem; com o último funcionário, a exclusão também remove IES, demais funcionários (nenhum), estudantes e contas. A auditoria permanece após as exclusões e identifica o funcionário solicitante como autor; os tokens das contas removidas deixam de autenticar.
