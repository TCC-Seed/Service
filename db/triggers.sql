-- --------------------------------------------------------------------------------------
-- Data de Criação ........: 14/09/2026                                                --
-- Autor(es) ..............: João Ginuino e Gabriela Lemos                             --
-- Versão .................: 1.0                                                       --
-- Banco de Dados .........: PostgreSQL                                                --
-- Descrição ..............: Criação idempotente da função e triggers de auditoria.   --
-- --------------------------------------------------------------------------------------

DO
$$
BEGIN
    IF to_regclass('public.auditoria') IS NULL THEN
        RAISE EXCEPTION 'Execute db/DDL.sql antes de db/triggers.sql: public.auditoria não existe';
    END IF;

    IF (SELECT count(*)
        FROM pg_attribute
        WHERE attrelid = 'public.auditoria'::regclass
          AND attname IN ('schema_tabela', 'tabela', 'registro_id', 'operacao', 'origem',
                          'usuario_id', 'username', 'conta_banco', 'valores_anteriores', 'valores_novos')
          AND NOT attisdropped) <> 10 THEN
        RAISE EXCEPTION 'public.auditoria não possui todas as colunas exigidas por db/triggers.sql';
    END IF;
END;
$$;

CREATE OR REPLACE FUNCTION public.registrar_auditoria() RETURNS trigger
    LANGUAGE plpgsql
    SECURITY DEFINER
    SET search_path = pg_catalog, pg_temp
AS
$$
DECLARE
    origem_ator    TEXT := 'banco';
    id_ator        BIGINT;
    nome_ator      TEXT;
    anterior       JSONB;
    novo           JSONB;
    chave          JSONB;
    linha_anterior JSONB;
    linha_nova     JSONB;
    conexao_dona   BOOLEAN;
BEGIN
    SELECT session_user = pg_get_userbyid(c.relowner)
    INTO conexao_dona
    FROM pg_class c
    WHERE c.oid = 'public.auditoria'::regclass;

    IF conexao_dona THEN
        origem_ator := nullif(current_setting('seed.audit_origem', true), '');
        IF origem_ator IS NULL OR origem_ator NOT IN ('usuario', 'cadastro_publico') THEN
            RAISE EXCEPTION 'Contexto de autoria da auditoria ausente ou inválido'
                USING ERRCODE = '42501';
        END IF;
        IF origem_ator = 'usuario' THEN
            id_ator := nullif(current_setting('seed.audit_usuario_id', true), '')::BIGINT;
            nome_ator := nullif(current_setting('seed.audit_username', true), '');
            IF id_ator IS NULL OR id_ator <= 0 OR nome_ator IS NULL THEN
                RAISE EXCEPTION 'Identificação do usuário obrigatória para auditoria'
                    USING ERRCODE = '42501';
            END IF;
        END IF;
    END IF;

    IF TG_OP <> 'INSERT' THEN
        linha_anterior := to_jsonb(OLD);
        anterior := linha_anterior;
    END IF;
    IF TG_OP <> 'DELETE' THEN
        linha_nova := to_jsonb(NEW);
        novo := linha_nova;
    END IF;

    SELECT jsonb_object_agg(a.attname, imagem -> a.attname ORDER BY chave_pk.ordinality)
    INTO chave
    FROM pg_index i
             CROSS JOIN LATERAL unnest(i.indkey) WITH ORDINALITY AS chave_pk(attnum, ordinality)
             JOIN pg_attribute a ON a.attrelid = i.indrelid AND a.attnum = chave_pk.attnum
             CROSS JOIN LATERAL (SELECT coalesce(linha_nova, linha_anterior) AS imagem) AS linha
    WHERE i.indrelid = TG_RELID
      AND i.indisprimary
      AND chave_pk.ordinality <= i.indnkeyatts;

    IF chave IS NULL THEN
        RAISE EXCEPTION 'Tabela %.% não possui chave primária para auditoria', TG_TABLE_SCHEMA, TG_TABLE_NAME
            USING ERRCODE = '23502';
    END IF;

    INSERT INTO public.auditoria
    (schema_tabela, tabela, registro_id, operacao, origem, usuario_id, username,
     conta_banco, valores_anteriores, valores_novos)
    VALUES (TG_TABLE_SCHEMA, TG_TABLE_NAME, chave, TG_OP, origem_ator, id_ator, nome_ator,
            session_user, anterior, novo);
    RETURN NULL;
END;
$$;

REVOKE ALL ON FUNCTION public.registrar_auditoria() FROM PUBLIC;

DO
$$
    DECLARE
        tabela TEXT;
    BEGIN
        FOREACH tabela IN ARRAY ARRAY [
            'ies', 'usuario', 'estudante', 'funcionario', 'evento', 'categoria_evento',
            'evento_ies', 'password_reset_token', 'formulario_base', 'formulario_personalizado',
            'pergunta_formulario_personalizado', 'formulario_pergunta',
            'resposta_formulario_personalizado', 'item_resposta_formulario_personalizado',
            'publicacao', 'categoria_publicacao'
            ]
            LOOP
                EXECUTE format('DROP TRIGGER IF EXISTS %I ON public.%I', 'auditar_' || tabela, tabela);
                EXECUTE format(
                        'CREATE TRIGGER %I AFTER INSERT OR UPDATE OR DELETE ON %I.%I '
                            'FOR EACH ROW EXECUTE FUNCTION public.registrar_auditoria()',
                        'auditar_' || tabela, 'public', tabela
                        );
            END LOOP;
    END;
$$;
