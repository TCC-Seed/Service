# Cadastro de funcionário permanece público temporariamente

O endpoint `/auth/cadastro/funcionario` fica público por enquanto, apesar da alternativa discutida de restringi-lo para evitar que qualquer visitante crie uma conta com role de funcionário. Público significa sem autenticação; a proteção CSRF continua exigindo token nas requisições de escrita. A decisão é provisória: a conta recebe `ROLE_FUNCIONARIO` após cadastro sem convite ou validação institucional externa; o ingresso em IES existente ainda exige a chave de vínculo. Rever antes de tratar essa role como privilégio confiável.
