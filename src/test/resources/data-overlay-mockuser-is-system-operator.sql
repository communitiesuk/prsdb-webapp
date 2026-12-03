-- Overlay script: makes the signed-in mock user (UVWXY) a system operator. Use it in any test that needs the signed-in
-- user to be a system operator when the base seed script has no system_operator rows (e.g. data-search.sql).
-- Apply on top of a base seed script, e.g.
--   listOf("data-search.sql", "data-overlay-mockuser-is-system-operator.sql")
INSERT INTO system_operator (id, created_date, last_modified_date, subject_identifier)
VALUES (1, '02/19/25', null, 'urn:fdc:gov.uk:2022:UVWXY');

SELECT setval(pg_get_serial_sequence('system_operator', 'id'), (SELECT MAX(id) FROM system_operator));
