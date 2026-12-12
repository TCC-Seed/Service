# Exportação em CSV sem identificar o estudante

A exportação da IES em CSV ([ADR 0023](0023-exportacao-ies-em-csv-com-snapshot.md)) deixa de levar o nome e a matrícula do estudante e não expõe mais o id da conta dele. No lugar do id entra `codigo_estudante`, um código aleatório (`E` seguido de 10 dígitos hexadecimais) criado a cada exportação: dentro de um mesmo ZIP, o código é o mesmo em `estudantes.csv`, `formularios_base/respostas.csv` e nos `respostas.csv` dos formulários personalizados, para as planilhas continuarem se ligando; entre duas exportações, os códigos mudam.

O motivo é que o app mostra ao funcionário as respostas do registro e dos formulários personalizados só de forma agregada ou anônima, com o mínimo de 3 estudantes. Com nome, matrícula e o id ligados às respostas, o arquivo desfazia essa proteção. Nascimento, gênero e país de origem continuam no arquivo, para a análise por perfil; o texto livre (anotação e respostas) também continua, porque é o conteúdo da análise. Os dados dos funcionários não mudam.

As colunas `id`, `nome` e `matricula` de `estudantes.csv`, `id_estudante` de `formularios_base/respostas.csv` e `id_usuario` dos `respostas.csv` dos formulários personalizados foram trocadas por `codigo_estudante`. Quem lê o CSV por nome de coluna precisa usar o nome novo.
