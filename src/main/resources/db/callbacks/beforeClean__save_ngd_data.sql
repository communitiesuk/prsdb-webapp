-- Stashes the NGD address data before a reset cleans the schema. afterMigrate__swap_in_ngd_data.sql swaps it back
-- in once the migrations have rebuilt the schema.
--
-- If an earlier reset failed and left its stash in the temp schema, this reuses that stash instead, so re-running the
-- reset carries on from it. It only does so if the stash is complete and public.address is empty, so neither copy of
-- the address data is ever thrown away. See "Recovering a failed database reset" in ReadMe.md.
DO
$$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_namespace WHERE nspname = 'temp') THEN
        CREATE SCHEMA temp;
        ALTER TABLE public.address SET SCHEMA temp;
        ALTER TABLE public.local_council SET SCHEMA temp;
        RETURN;
    END IF;

    IF to_regclass('temp.address') IS NULL OR to_regclass('temp.local_council') IS NULL THEN
        RAISE EXCEPTION 'NGD address stash: the temp schema exists but does not hold both stashed tables (address and local_council)';
    END IF;

    -- Checked separately because the query can't be planned if public.address doesn't exist
    IF to_regclass('public.address') IS NOT NULL THEN
        IF EXISTS (SELECT 1 FROM public.address) THEN
            RAISE EXCEPTION 'NGD address stash: both temp.address and public.address hold address data, so choose which to keep';
        END IF;
    END IF;
END
$$;
