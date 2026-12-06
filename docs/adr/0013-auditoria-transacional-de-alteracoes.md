# Auditoria transacional de alterações

As criações, alterações e exclusões de registros do Seed serão auditadas por triggers no PostgreSQL, com identificação da tabela e do registro, operação, autoria, data e hora e valores anteriores e novos. A cobertura atual inclui `ies`, `usuario`, `estudante` e `funcionario`; publicações, eventos e formulários não são auditados por esta decisão. Novas tabelas de negócio deverão incluir auditoria nas respectivas migrações. Consultas, alterações de estrutura e histórico de login ficam fora deste escopo. Um UPDATE só de senha/hash, token ou chave da IES gera evento, mas esses valores não aparecem no snapshot.

A auditoria participa da mesma transação da alteração: se o registro de auditoria falhar, a alteração será cancelada; se a operação for revertida, seu histórico também será revertido. Escolhemos manter o histórico consistente com os dados confirmados, em vez de registrar tentativas malsucedidas, que exigiriam um mecanismo separado.

Nas operações autenticadas, a aplicação informa a identidade obtida da autenticação, com contexto restrito à transação. Cadastros públicos são identificados como tal, sem atribuir a um usuário ainda não autenticado uma identidade verificada. Alterações administrativas diretas registram a conta conectada ao PostgreSQL; uma conta compartilhada não permite identificar a pessoa física. A identificação histórica deve sobreviver à exclusão do usuário autor, sem exclusão em cascata dos registros de auditoria.

Senhas, hashes de senha, tokens e a chave de vínculo da IES não serão copiados para os valores auditados. A tabela de auditoria terá acesso exclusivo da administração do banco, sem endpoints e sem permissões de leitura, alteração ou exclusão para a aplicação; a gravação ocorrerá exclusivamente pelo mecanismo privilegiado dos triggers. A própria tabela de auditoria não será auditada recursivamente.

Inicialmente não haverá exclusão automática do histórico em desenvolvimento. O prazo de retenção dos dados pessoais nele contidos deverá ser definido antes da produção.
