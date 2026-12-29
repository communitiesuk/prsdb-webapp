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

If you can't work out how to make them match, see [Last resort: reload the addresses](#last-resort-reload-the-addresses).

### The local councils don't match

Usually a migration has changed local council ids since the last reset. The stashed addresses refer to councils by id,
so point them at the migrated councils with the same custodian codes:

1. Run the script below. It only changes the `temp` schema, and changes nothing if it fails.
2. If it fails because some stashed councils are not in `public.local_council` (a council has been removed, or its
   custodian code has changed), decide where each one's addresses should go and add it to `removed_councils` at the
   top of the script. Either:
   - map it to a migrated council's custodian code, for example the council it merged into or its new custodian
     code, or
   - map it to `null` to leave its addresses without a council. This is what `NgdAddressLoader` does with an address
     whose custodian code doesn't match a council, so a full reload would give these addresses the same result.

   Then run the script again.
3. Re-run the reset. It reuses the stash and swaps it in.

```sql
-- Remap the stashed addresses to the migrated local council ids
DO
$$
DECLARE
    -- Where to move the addresses of stashed councils that are not in public.local_council. Map each one's custodian
    -- code to a migrated council's custodian code, or to null to leave its addresses without a council, for example
    -- '{"1234": "5678", "9999": null}'
    removed_councils CONSTANT JSONB := '{}';
    unmapped_councils         TEXT;
    unknown_targets           TEXT;
BEGIN
    SELECT string_agg(t.custodian_code, ', ')
    INTO unmapped_councils
    FROM temp.local_council t
    WHERE NOT EXISTS (SELECT 1 FROM public.local_council p WHERE p.custodian_code = t.custodian_code)
      AND removed_councils -> t.custodian_code IS NULL;
    IF unmapped_councils IS NOT NULL THEN
        RAISE EXCEPTION 'These stashed local councils are not in public.local_council, so add them to removed_councils: %',
            unmapped_councils;
    END IF;

    SELECT string_agg(target, ', ')
    INTO unknown_targets
    FROM jsonb_each_text(removed_councils) AS mapping(code, target)
    WHERE target IS NOT NULL
      AND NOT EXISTS (SELECT 1 FROM public.local_council p WHERE p.custodian_code = target);
    IF unknown_targets IS NOT NULL THEN
        RAISE EXCEPTION 'removed_councils maps to custodian codes that are not in public.local_council: %', unknown_targets;
    END IF;

    -- The swap re-adds this foreign key, pointing at public.local_council
    EXECUTE (SELECT format('ALTER TABLE temp.address DROP CONSTRAINT %I', conname)
             FROM pg_constraint
             WHERE conrelid = 'temp.address'::regclass AND confrelid = 'temp.local_council'::regclass);

    UPDATE temp.address a
    SET local_council_id = NULL
    FROM temp.local_council t
    WHERE a.local_council_id = t.id
      AND removed_councils -> t.custodian_code = 'null'::JSONB;

    UPDATE temp.address a
    SET local_council_id = p.id
    FROM temp.local_council t
             JOIN public.local_council p
                  ON p.custodian_code = coalesce(removed_councils ->> t.custodian_code, t.custodian_code)
    WHERE a.local_council_id = t.id
      AND t.id <> p.id;

    DELETE FROM temp.local_council t
    WHERE NOT EXISTS (SELECT 1 FROM public.local_council p WHERE p.id = t.id AND p.custodian_code = t.custodian_code);
END
$$;
```

### Last resort: reload the addresses

Run `DROP SCHEMA temp CASCADE;` and re-run the reset. `NgdAddressLoader` then reloads all the addresses, which can take
several hours, and address searches find nothing until it finishes. Only do this if you can't make the stash match,
or it has been changed by hand and you can't be sure it is still correct.

## A migration fails

Migrate step, any other error. The address data is stashed in `temp`. Fix the migration and deploy it, then re-run the
reset.

## An earlier reset's stash can't be reused

Clean step, `NGD address stash: ...`. Nothing has been cleaned.

- If both `temp.address` and `public.address` hold data, keep whichever holds the NGD addresses, then re-run the
  reset. Compare `SELECT count(*) FROM temp.address;` with `SELECT count(*) FROM public.address;`.
  - Usually `public.address` only holds a few addresses that someone entered manually while the stash was waiting to
    be fixed. Run `DROP TABLE public.address CASCADE;` to keep the stash. The reset would delete those addresses
    anyway.
  - If `public.address` holds the NGD addresses too, for example because they have been reloaded, run
    `DROP SCHEMA temp CASCADE;` to keep `public.address`. The reset stashes it as usual, so nothing needs reloading.
- If `temp` doesn't hold both tables, it has been changed by hand. Check what is in it, and once nothing in it is
  needed, run `DROP SCHEMA temp CASCADE;` and re-run the reset. If `public.address` is empty, this is the
  [last resort](#last-resort-reload-the-addresses): the addresses have to be reloaded.
