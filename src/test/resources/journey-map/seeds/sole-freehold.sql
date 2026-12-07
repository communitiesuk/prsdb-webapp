UPDATE property_ownership SET ownership_type = 2 WHERE id = 1;
DELETE FROM freeholder WHERE property_ownership_id = 1;
