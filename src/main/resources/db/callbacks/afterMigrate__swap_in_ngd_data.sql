-- After a reset (see beforeClean__save_ngd_data.sql), replaces the freshly migrated, empty address table with the
-- stashed one, keeping the NGD addresses and NgdAddressLoader's progress comment. Does nothing unless the temp schema
-- exists. Runs in one transaction, so if a check fails the swap changes nothing and the stash stays in temp.
--
-- If a check fails, the schema has still been rebuilt but address is empty. Make temp.address match public.address,
-- then re-run the reset, which reuses the stash (see beforeClean__save_ngd_data.sql). See "Recovering a failed database
-- reset" in ReadMe.md. The error messages start with "NGD address stash:", which reset-database.yml looks for.
DO
$$
DECLARE
    address_foreign_keys TEXT[];
    statement            TEXT;
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_namespace WHERE nspname = 'temp') THEN
        RETURN;
    END IF;

    -- Stashed addresses refer to councils by id, so the ids must mean the same councils
    IF EXISTS (SELECT id, custodian_code FROM temp.local_council
               EXCEPT
               SELECT id, custodian_code FROM public.local_council) THEN
        RAISE EXCEPTION 'NGD address stash: the stashed local_council ids and custodian codes do not match the migrated local_council table';
    END IF;

    IF EXISTS ((SELECT column_name, data_type, character_maximum_length, is_nullable, column_default, is_identity
                FROM information_schema.columns WHERE table_schema = 'temp' AND table_name = 'address'
                EXCEPT
                SELECT column_name, data_type, character_maximum_length, is_nullable, column_default, is_identity
                FROM information_schema.columns WHERE table_schema = 'public' AND table_name = 'address')
               UNION ALL
               (SELECT column_name, data_type, character_maximum_length, is_nullable, column_default, is_identity
                FROM information_schema.columns WHERE table_schema = 'public' AND table_name = 'address'
                EXCEPT
                SELECT column_name, data_type, character_maximum_length, is_nullable, column_default, is_identity
                FROM information_schema.columns WHERE table_schema = 'temp' AND table_name = 'address')) THEN
        RAISE EXCEPTION 'NGD address stash: the stashed address table has different columns from the migrated address table';
    END IF;

    IF EXISTS ((SELECT replace(indexdef, ' ON temp.', ' ON ') FROM pg_indexes
                WHERE schemaname = 'temp' AND tablename = 'address'
                EXCEPT
                SELECT replace(indexdef, ' ON public.', ' ON ') FROM pg_indexes
                WHERE schemaname = 'public' AND tablename = 'address')
               UNION ALL
               (SELECT replace(indexdef, ' ON public.', ' ON ') FROM pg_indexes
                WHERE schemaname = 'public' AND tablename = 'address'
                EXCEPT
                SELECT replace(indexdef, ' ON temp.', ' ON ') FROM pg_indexes
                WHERE schemaname = 'temp' AND tablename = 'address')) THEN
        RAISE EXCEPTION 'NGD address stash: the stashed address table has different indexes from the migrated address table';
    END IF;

    SELECT coalesce(array_agg(format('ALTER TABLE %s ADD CONSTRAINT %I %s',
                                     conrelid::regclass::text, conname, pg_get_constraintdef(oid))), '{}')
    INTO address_foreign_keys
    FROM pg_constraint
    WHERE contype = 'f'
      AND (conrelid = 'public.address'::regclass OR confrelid = 'public.address'::regclass);

    DROP TABLE temp.local_council CASCADE;
    DROP TABLE public.address CASCADE;
    ALTER TABLE temp.address SET SCHEMA public;
    DROP SCHEMA temp;

    FOREACH statement IN ARRAY address_foreign_keys LOOP
        EXECUTE statement;
    END LOOP;
END
$$;
