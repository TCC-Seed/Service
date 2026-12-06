# Auditoria transacional de alterações

As criações, alterações e exclusões de registros do Seed são auditadas por triggers no PostgreSQL, com identificação da tabela e da chave primária completa, operação, autoria, data e hora e snapshots de todas as colunas. A cobertura do DDL de bancos novos inclui todas as tabelas de negócio e associações; `public.auditoria` é excluída para evitar recursão. Novas tabelas de negócio devem incluir trigger e teste de auditoria na mesma migração. Consultas, alterações de estrutura, `TRUNCATE` e histórico de login ficam fora deste escopo.

A auditoria participa da mesma transação da alteração: se o registro de auditoria falhar, a alteração será cancelada; se a operação for revertida, seu histórico também será revertido. Escolhemos manter o histórico consistente com os dados confirmados, em vez de registrar tentativas malsucedidas, que exigiriam um mecanismo separado.

Nas operações autenticadas, a aplicação informa a identidade obtida da autenticação, com contexto restrito à transação. Cadastros públicos são identificados como tal, sem atribuir a um usuário ainda não autenticado uma identidade verificada. Alterações administrativas diretas registram a conta conectada ao PostgreSQL; uma conta compartilhada não permite identificar a pessoa física. A identificação histórica deve sobreviver à exclusão do usuário autor, sem exclusão em cascata dos registros de auditoria.

Todos os valores persistidos serão copiados para os snapshots, incluindo hashes de senha, tokens e a chave de vínculo da IES. Aceitamos a maior exposição desses dados históricos para manter o registro integral solicitado; por isso, a tabela de auditoria terá acesso exclusivo da administração do banco, sem endpoints e sem permissões de leitura, alteração ou exclusão para a aplicação. A gravação ocorrerá exclusivamente pelo mecanismo privilegiado dos triggers. A própria tabela de auditoria não será auditada recursivamente.

O DDL e os testes desta decisão cobrem bancos novos. A migração legada existente não foi alterada; bancos que já a aplicaram mantêm `auditoria.registro` e sua cobertura anterior até uma decisão de migração separada.

Inicialmente não haverá exclusão automática do histórico em desenvolvimento. O prazo de retenção dos dados pessoais nele contidos deverá ser definido antes da produção.
