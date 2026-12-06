# Usar Usuario existente com cadastros por tipo

As credenciais pertencem à hierarquia `Usuario`, que já possui os subtipos `Estudante` e `Funcionario`, mas não há um usuário concreto sem perfil. O cadastro cria o subtipo correspondente nos endpoints separados `/auth/cadastro/estudante` e `/auth/cadastro/funcionario`, em vez de introduzir uma identidade genérica, para preservar os campos obrigatórios e o tipo de usuário existente; login e atualização de conta operam sobre a identidade comum.
