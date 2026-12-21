-- Stashes the NGD address data before a reset cleans the schema. afterMigrate__swap_in_ngd_data.sql swaps it back
-- in once the migrations have rebuilt the schema. CREATE SCHEMA fails if an earlier reset left tables stashed, so they
-- are never overwritten.
CREATE SCHEMA temp;
ALTER TABLE public.address SET SCHEMA temp;
ALTER TABLE public.local_council SET SCHEMA temp;
