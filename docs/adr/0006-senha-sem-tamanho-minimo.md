# Senha sem tamanho mínimo no cadastro

O cadastro inicial não impõe tamanho mínimo à senha; a validação exige que o campo esteja presente, e as senhas são armazenadas com Argon2. Essa decisão não define a política de redefinição: o endpoint de redefinição atualmente exige de 8 a 72 caracteres, regra documentada separadamente no README.
