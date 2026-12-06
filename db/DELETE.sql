-- --------------------------------------------------------------------------------------
-- Data de Criação ........: 14/09/2026                                                --
-- Autor(es) ..............: João Ginuino e Gabriela Lemos                             --
-- Versão .................: 1.0                                                       --
-- Banco de Dados .........: PostgreSQL                                                --
-- Descrição ..............: Remove as tabelas e estruturas definidas no DDL atual.    --
-- --------------------------------------------------------------------------------------

BEGIN TRANSACTION;

-- Remover primeiro as tabelas que possuem chaves estrangeiras para outras tabelas.
-- Os triggers dessas tabelas são removidos automaticamente junto com elas.
DROP TABLE IF EXISTS public.CATEGORIA_EVENTO;
DROP TABLE IF EXISTS public.EVENTO_IES;
DROP TABLE IF EXISTS public.password_reset_token;
DROP TABLE IF EXISTS public.FORMULARIO_BASE;
DROP TABLE IF EXISTS public.FORMULARIO_PERGUNTA;
DROP TABLE IF EXISTS public.ITEM_RESPOSTA_FORMULARIO_PERSONALIZADO;
DROP TABLE IF EXISTS public.RESPOSTA_FORMULARIO_PERSONALIZADO;
DROP TABLE IF EXISTS public.CATEGORIA_PUBLICACAO;
DROP TABLE IF EXISTS public.PUBLICACAO;

-- Remover tabelas de associação/dependentes antes de USUARIO, IES e EVENTO.
DROP TABLE IF EXISTS public.FUNCIONARIO;
DROP TABLE IF EXISTS public.ESTUDANTE;
DROP TABLE IF EXISTS public.FORMULARIO_PERSONALIZADO;
DROP TABLE IF EXISTS public.PERGUNTA_FORMULARIO_PERSONALIZADO;
DROP TABLE IF EXISTS public.EVENTO;

-- Tabelas sem dependentes restantes, incluindo o destino dos eventos de auditoria.
DROP TABLE IF EXISTS public.USUARIO;
DROP TABLE IF EXISTS public.IES;
DROP TABLE IF EXISTS public.auditoria;

-- Remove a função de trigger depois que as tabelas e seus triggers foram removidos.
-- CASCADE também limpa qualquer trigger remanescente ligado à função.
DROP FUNCTION IF EXISTS public.registrar_auditoria() CASCADE;

DROP DOMAIN IF EXISTS public.EMAIL;
DROP TYPE IF EXISTS public.GENERO;
DROP TYPE IF EXISTS public.TIPO_USUARIO;

COMMIT;
