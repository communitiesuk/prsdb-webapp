UPDATE property_ownership SET address_id = (SELECT address_id FROM property_ownership WHERE id = 52) WHERE id = 1;
