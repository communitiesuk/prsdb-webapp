# Recovering a failed database reset

The Reset database workflow (`.github/workflows/reset-database.yml`) keeps the NGD address data. Before cleaning, it
moves the `address` and `local_council` tables into a `temp` schema. After migrating,
`afterMigrate__swap_in_ngd_data.sql` checks that the stashed tables still match the migrated ones and swaps `address`
back in. If a reset fails, its error annotation says which of the cases below applies.

To run SQL against an environment's database, see
[Connecting to the database](https://github.com/communitiesuk/prsdb-infra#connecting-to-the-database) in the infra
README.

Until the reset succeeds, the environment's `address` table may be empty, so address searches find nothing.

## The database doesn't match the checked-out migrations

Validate step. Nothing has changed. Finish or re-run the environment's deploy, then re-run the reset.

## The stashed address data doesn't match the rebuilt schema

Migrate step, `NGD address stash: the stashed ...`. The schema has been rebuilt, `address` is empty and the address
data is still in `temp`.

### The address table has different columns or indexes

Usually a migration has changed the `address` table since the last reset.

1. Make `temp.address` match `public.address`, for example by running that migration's `ALTER TABLE` or
   `CREATE INDEX` against `temp.address` instead.
2. Re-run the reset. It reuses the stash and swaps it in.

### The local councils don't match

Usually a migration has changed local council ids since the last reset. The stashed addresses refer to councils by id,
so point them at the migrated councils with the same custodian codes:

1. Run the script below. It only changes the `temp` schema, and changes nothing if a stashed council no longer
   exists.
2. Re-run the reset. It reuses the stash and swaps it in.

```sql
-- Remap the stashed addresses to the migrated local council ids
DO
$$
BEGIN
    IF EXISTS (SELECT 1 FROM temp.local_council t
               WHERE NOT EXISTS (SELECT 1 FROM public.local_council p WHERE p.custodian_code = t.custodian_code)) THEN
        RAISE EXCEPTION 'Some stashed local councils are not in public.local_council, so their addresses cannot be remapped';
    END IF;

    -- The swap re-adds this foreign key, pointing at public.local_council
    EXECUTE (SELECT format('ALTER TABLE temp.address DROP CONSTRAINT %I', conname)
             FROM pg_constraint
             WHERE conrelid = 'temp.address'::regclass AND confrelid = 'temp.local_council'::regclass);

    UPDATE temp.address a
    SET local_council_id = p.id
    FROM temp.local_council t
             JOIN public.local_council p USING (custodian_code)
    WHERE a.local_council_id = t.id
      AND t.id <> p.id;

    DELETE FROM temp.local_council t
    WHERE NOT EXISTS (SELECT 1 FROM public.local_council p WHERE p.id = t.id AND p.custodian_code = t.custodian_code);
END
$$;
```

If the script fails because a council has been removed, decide what should happen to its addresses. Otherwise, run
`DROP SCHEMA temp CASCADE;` and re-run the reset. `NgdAddressLoader` then reloads all the addresses, which can take several hours.

### You don't want to fix the stash

Run `DROP SCHEMA temp CASCADE;` and re-run the reset. `NgdAddressLoader` then reloads all the addresses, which can take several hours.

## A migration fails

Migrate step, any other error. The address data is stashed in `temp`. Fix the migration and deploy it, then re-run the
reset.

## An earlier reset's stash can't be reused

Clean step, `NGD address stash: ...`. Nothing has been cleaned.

- If both `temp.address` and `public.address` hold data, choose one. Run `DROP TABLE public.address CASCADE;` to keep
  the stash, or `DROP SCHEMA temp CASCADE;` to keep `public.address`, then re-run the reset. `public.address` can
  hold data if someone entered an address manually while the stash was waiting to be fixed.
- If `temp` doesn't hold both tables, it has been changed by hand. Check what is in it, run `DROP SCHEMA temp CASCADE;`
  once nothing in it is needed, then re-run the reset.
