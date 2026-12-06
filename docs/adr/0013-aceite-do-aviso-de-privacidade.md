# Aceite do aviso de privacidade guardado na conta

O Seed trata dados de saúde, que a LGPD classifica como dados pessoais sensíveis (art. 11): o tratamento depende de consentimento específico e destacado, e cabe ao controlador provar que ele foi obtido (art. 8º, § 2º). Por isso o cadastro público de estudante e de funcionário exige a versão do aviso de privacidade aceito, e a conta guarda essa versão e a data e hora do aceite.

A versão é a data do aviso (AAAA-MM-DD) e vem do cliente, que mostra o texto; a data e hora do aceite vêm do relógio do servidor em `America/Sao_Paulo`, para não depender do aparelho da pessoa. O DTO valida o padrão textual da versão, mas atualmente não valida a existência da data no calendário. Um booleano de aceite não foi usado: sempre verdadeiro, ele não diria qual texto foi aceito. O cadastro inicial de estudante também aplica idade mínima de 18 anos; essa regra é independente do aceite e a edição posterior da data de nascimento não a repete.

As duas colunas ficam em `usuario`, porque o aceite pertence à conta e vale para os dois tipos. São anuláveis: contas criadas antes desta versão não têm aceite registrado e não são bloqueadas. Uma tabela separada de aceites, com histórico de versões, fica para quando o aviso mudar e for preciso pedir um novo aceite.
