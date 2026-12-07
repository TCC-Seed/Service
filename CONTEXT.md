# Seed — pessoas e instituições

Este contexto define as pessoas reconhecidas pelo Seed e sua relação com instituições de ensino superior.

## Pessoas e perfis

**Usuário**:
Pessoa cadastrada no Seed como estudante ou funcionário. Seu nome de usuário (username) é o identificador único de login; o e-mail é um dado do cadastro.
_Evitar_: conta genérica, perfil genérico

**Estudante**:
Usuário cujo tipo é estudante, possui dados acadêmicos próprios, incluindo matrícula e dados pessoais, e pertence a exatamente uma IES.
_Evitar_: aluno, usuário estudante

**Funcionário**:
Usuário cujo tipo é funcionário, que possui dados profissionais próprios, incluindo nome e formação, e trabalha em exatamente uma IES.
_Evitar_: colaborador, usuário funcionário

**Tipo de usuário**:
Classificação do usuário como estudante ou funcionário.
_Evitar_: tipo de conta, role

**Role de acesso**:
Categoria de autorização associada ao tipo de usuário: estudante ou funcionário.
_Evitar_: papel, tipo de usuário

**Link de redefinição de senha**:
Link temporário e de uso único enviado ao e-mail do usuário para que ele escolha uma nova senha. A posse do link autoriza a redefinição e invalida as sessões anteriores.
_Evitar_: link de recuperação, token de senha

**Aviso de privacidade aceito**:
Versão do aviso apresentada no cadastro e registrada com a data e hora do aceite daquela conta.
_Evitar_: consentimento booleano

## Instituições e vínculos

**IES**:
Instituição de ensino superior registrada no Seed, distinta das demais mesmo que tenha o mesmo nome; nome e região administrativa são dados descritivos. Uma IES ativa possui pelo menos um funcionário vinculado.
_Evitar_: faculdade, campus

**Vínculo com IES**:
Relação entre um usuário e sua única IES. Uma IES possui um ou mais funcionários e pode possuir vários estudantes; cada estudante e cada funcionário pertencem a exatamente uma instituição.
_Evitar_: usuário da instituição, matrícula institucional

**Funcionário vinculado à IES**:
Funcionário que trabalha em sua única IES e está autorizado a administrar os dados dessa instituição.
_Evitar_: funcionário de qualquer IES, administrador global

**Chave de vínculo da IES**:
Credencial privada de uma IES, acessível apenas aos seus funcionários vinculados e compartilhada para permitir a entrada de novos funcionários nessa instituição.
_Evitar_: senha do funcionário, identificador público da IES

## Dados acadêmicos e pessoais

**Matrícula**:
Identificador acadêmico único de um estudante.
_Evitar_: número de usuário

**Gênero**:
Categoria informada para um estudante: feminino, masculino, não informar ou outro.
_Evitar_: sexo

## Publicações

**Evento**:
Atividade associada a uma ou mais IES, visível às pessoas vinculadas a qualquer uma delas.
_Evitar_: evento global

**Publicação**:
Conteúdo criado por um funcionário e visível aos estudantes e funcionários vinculados à mesma IES.
_Evitar_: comunicado global, publicação de outra IES

**Comunicado institucional**:
Mensagem enviada por um funcionário aos estudantes vinculados à sua IES, identificada pela instituição e sem identificação nominal do funcionário.
_Evitar_: comunicado global, mensagem de funcionário para estudante de outra IES

**Categoria da publicação**:
Rótulo textual que classifica uma publicação; uma publicação pode ter várias categorias.
_Evitar_: categoria global, tipo de publicação

## Histórico de alterações

**Registro de auditoria do Seed**:
Registro de uma criação, alteração ou exclusão de dados do Seed, com autoria, data e hora e todos os valores anteriores e novos, inclusive credenciais armazenadas.
_Evitar_: registro de autenticação, histórico de login

## Formulários personalizados

**Formulário personalizado**:
Questionário criado por um funcionário e pertencente a uma única IES; sua IES determina quais funcionários podem administrá-lo e quais estudantes podem respondê-lo.
_Evitar_: formulário global, formulário por funcionário

**Pergunta reutilizável**:
Enunciado compartilhável entre formulários, identificado sem diferenciar espaços externos ou maiúsculas e minúsculas; seu texto não é alterado depois de criado.
_Evitar_: pergunta exclusiva do formulário

**Tentativa de resposta**:
Uma submissão independente de um estudante para um formulário. Um estudante pode criar várias tentativas e cada tentativa pode estar incompleta.
_Evitar_: resposta única do formulário

**Tentativa preenchida**:
Tentativa que contém uma resposta não vazia para cada pergunta do formulário.
_Evitar_: formulário concluído (quando puder ser confundido com encerramento do formulário)

## Formulário base

**Resposta do formulário base**:
Registro de acompanhamento preenchido por um estudante em uma data, composto por 15 avaliações opcionais, cada uma com nota de 1 a 5 quando informada; 1 representa a pior avaliação e 5 a melhor. Uma avaliação nula significa que a seção não foi avaliada. O registro também pode ter uma anotação opcional. Consultas de funcionários omitem dados pessoais do estudante; a exportação da IES liga o registro ao estudante pelo ID interno.
_Evitar_: formulário personalizado, resposta global

## Exportação de dados

**Exportação de dados da IES**:
Conjunto dos dados acadêmicos e institucionais da IES disponibilizado a um funcionário vinculado àquela instituição, com respostas ligadas às pessoas por identificadores e sem credenciais ou dados de autenticação.
_Evitar_: exportação global, backup de contas
