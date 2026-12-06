---
status: superseded by ADR-0011
---

# Vínculo de funcionário e chave privada da IES

Esta decisão histórica permitia criação por funcionário autenticado e múltiplos vínculos de funcionário. A ADR-0011 substituiu essas regras: hoje, a IES é criada somente com o cadastro público do primeiro funcionário e cada funcionário pertence a uma única IES. Mantêm-se as regras de chave privada descritas abaixo.

A chave de vínculo é um segredo aleatório recuperável, pois os funcionários precisam consultá-la e compartilhá-la. Um hash unidirecional de senha não atenderia a essa necessidade. Qualquer funcionário vinculado pode trocar a chave, sem revogar vínculos existentes. A criação permanece livre: a chave controla a entrada em uma instituição cadastrada, mas não comprova a legitimidade de seu criador.

A decisão histórica de excluir a IES preservando usuários também foi substituída pelas ADRs 0011 e 0012. A chave de vínculo permanece recuperável, é compartilhada para ingresso de funcionário e pode ser renovada por funcionário da própria IES; renovar a chave bloqueia novos ingressos com a antiga sem remover vínculos existentes.
