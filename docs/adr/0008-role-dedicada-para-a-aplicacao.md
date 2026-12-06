# Supersedida: aplicação conecta com conta existente

Esta decisão foi supersedida para ambientes gerenciados que não permitem criar roles com senha. O backend usa a conta existente configurada em `spring.datasource.username`, que é proprietária dos objetos. `db/ROLE.sql` foi desativado e não é executado. Como consequência, essa conta também pode alterar ou apagar os dados de auditoria, os triggers e sua função; a auditoria não é à prova de adulteração neste modelo.
