ALTER TABLE property_ownership
    ADD COLUMN has_occupancy_been_updated BOOLEAN NOT NULL DEFAULT false;

ALTER TABLE property_ownership_aud
    ADD COLUMN has_occupancy_been_updated BOOLEAN;

UPDATE property_ownership
SET has_occupancy_been_updated =
        CASE
            WHEN is_occupied THEN last_occupied_date IS DISTINCT FROM (created_date AT TIME ZONE 'Europe/London')::date
            ELSE last_occupied_date IS NOT NULL
        END;

UPDATE property_ownership_aud
SET has_occupancy_been_updated =
        CASE
            WHEN is_occupied IS NULL THEN NULL
            WHEN is_occupied THEN last_occupied_date IS DISTINCT FROM (created_date AT TIME ZONE 'Europe/London')::date
            ELSE last_occupied_date IS NOT NULL
        END;

ALTER TABLE property_ownership
    DROP COLUMN last_occupied_date;

ALTER TABLE property_ownership_aud
    DROP COLUMN last_occupied_date;
