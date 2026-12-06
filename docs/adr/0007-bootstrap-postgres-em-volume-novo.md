# Inicializar o PostgreSQL apenas em volume novo

O Compose monta DDL, role, triggers e dados de demonstração na pasta de inicialização da imagem oficial PostgreSQL 17, executada somente quando o diretório de dados está vazio. Para preservar volumes existentes e evitar reaplicar DDL não idempotente, migrações em bancos existentes são manuais e não removem o volume.
