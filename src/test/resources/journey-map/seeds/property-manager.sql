INSERT INTO property_manager (id, created_date, name, email)
VALUES (100, current_timestamp, 'Pat Manager', 'pat.manager@example.com');
SELECT setval(pg_get_serial_sequence('property_manager', 'id'), (SELECT MAX(id) FROM property_manager));
UPDATE property_ownership SET property_manager_id = 100 WHERE id = 1;
