-- Restore tables to state expected in migration V1.1
-- Later migrations re-add these columns, and V1_71 makes the NGD loader backfill them
ALTER TABLE temp.address DROP COLUMN IF EXISTS country, DROP COLUMN IF EXISTS gss, DROP COLUMN IF EXISTS is_international;
ALTER TABLE temp.address RENAME COLUMN local_council_id TO local_authority_id;
ALTER TABLE temp.local_council RENAME TO local_authority;

ALTER TABLE temp.address SET SCHEMA public;
ALTER TABLE temp.local_authority SET SCHEMA public;
DROP SCHEMA temp;
