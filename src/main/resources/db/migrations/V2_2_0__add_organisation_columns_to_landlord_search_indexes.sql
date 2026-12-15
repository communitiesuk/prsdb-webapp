-- Rebuild landlord search indexes to include organisation landlord columns.
-- Organisation columns are NULL for individual landlords and gin/gist_landlord_details skip NULLs,
-- so the indexed value for individual landlords is unchanged.
DROP INDEX IF EXISTS landlord_details_gin_idx;
DROP INDEX IF EXISTS landlord_details_gist_idx;
CREATE INDEX landlord_details_gin_idx ON landlord USING gin (gin_landlord_details(individual_phone_number, individual_email, individual_name, organisation_phone_number, organisation_email, organisation_landlord_name) gin_trgm_ops);
CREATE INDEX landlord_details_gist_idx ON landlord USING gist (gist_landlord_details(individual_phone_number, individual_email, individual_name, organisation_phone_number, organisation_email, organisation_landlord_name) gist_trgm_ops(siglen=256));
