-- Edge cases for the outstanding actions rule.
-- Apply on top of data-mockuser-landlord-with-many-compliance-actions.sql.
-- Adds properties 12-27 for landlord 1, and landlord 2 with property 28. Sets every compliance row to a valid baseline,
-- then gives each property one deviation. OutstandingActionsPersistenceTests lists which properties have outstanding actions.
-- 1 all valid, 2 licence provide later, 3 tenancy provide later, 4 no compliance, 5 no compliance with tenancy provide later,
-- 6 no gas supply, 7 gas provide later, 8 gas supply unknown, 9 gas cert missing, 10 gas expired, 11 electrical provide later,
-- 12 EIC valid, 13 EIC expired, 14 EICR expired, 15 EICR expires today, 16 no electrical cert, 17 EPC provide later,
-- 18 EPC missing, 19 EPC exempt, 20 EPC expired, 21 EPC expires today, 22 low EPC rating, 23 low rating expired with tenancy
-- started before expiry, 24 low rating with MEES exemption, 25 lower case low rating, 26 unoccupied, 27 inactive,
-- 28 another landlord's property with licence provide later.
-- "Today" is the Europe/London date, to match the application.

INSERT INTO prsdb_user (id, created_date)
VALUES ('urn:fdc:gov.uk:2022:OUTSTANDING-OTHER', '10/14/24');

INSERT INTO registration_number (id, created_date, number, type)
SELECT id, '3/26/25', 9000000000 + id, CASE WHEN id = 30 THEN 1 ELSE 0 END
FROM generate_series(13, 30) AS id;
SELECT setval(pg_get_serial_sequence('registration_number', 'id'), (SELECT MAX(id) FROM registration_number));

INSERT INTO address (id, created_date, last_modified_date, uprn, single_line_address, local_council_id, postcode)
SELECT id, '09/13/24', '09/13/24', id, id || ' Edge Case Street', 2, 'EG1 1EG'
FROM generate_series(13, 30) AS id;
SELECT setval(pg_get_serial_sequence('address', 'id'), (SELECT MAX(id) FROM address));

INSERT INTO landlord (id, created_date, last_modified_date, registration_number_id, individual_address_id, individual_date_of_birth,
                      is_active, individual_phone_number, individual_subject_identifier, individual_name, individual_email, individual_country_of_residence, individual_is_verified, individual_has_accepted_privacy_notice)
VALUES (2, '09/13/24', '09/13/24', 30, 30, '09/13/2000', true, 07111111112, 'urn:fdc:gov.uk:2022:OUTSTANDING-OTHER',
        'Other Landlord', 'other.landlord@example.com', 'England or Wales', false, true);
SELECT setval(pg_get_serial_sequence('landlord', 'id'), (SELECT MAX(id) FROM landlord));

INSERT INTO property_ownership (id, is_active, ownership_type, current_num_households, current_num_tenants, registration_number_id, address_id, created_date, property_build_type,
                                num_bedrooms, bills_included_list, custom_bills_included, furnished_status, rent_frequency, custom_rent_frequency, rent_amount, is_occupied, correspondence_email, correspondence_address_id, renewal_date, paid_for_until)
SELECT id, true, 1, 1, 2, id + 1, id + 1, current_date, 1, 1, null, null, 2, 1, null, 123.12, true, 'email@example.com', 1, current_date + 365, current_date + 365
FROM generate_series(12, 28) AS id;
SELECT setval(pg_get_serial_sequence('property_ownership', 'id'), (SELECT MAX(id) FROM property_ownership));

INSERT INTO ownership_link (landlord_id, landlordship_id, created_date)
SELECT CASE WHEN id = 28 THEN 2 ELSE 1 END, id, '2025-01-15'
FROM generate_series(12, 28) AS id;

INSERT INTO property_compliance (id, property_ownership_id, created_date, last_modified_date)
SELECT id, id, '01/01/25', '01/01/25'
FROM generate_series(12, 28) AS id;
SELECT setval(pg_get_serial_sequence('property_compliance', 'id'), (SELECT MAX(id) FROM property_compliance));

DELETE FROM property_compliance WHERE property_ownership_id IN (4, 5);

UPDATE property_ownership
SET license_provide_later = id IN (2, 26, 27, 28),
    tenancy_provide_later = id IN (3, 5),
    is_occupied = id <> 26,
    is_active = id <> 27;

-- Valid baseline for every compliance row
UPDATE property_compliance
SET has_gas_supply = true,
    gas_safety_cert_issue_date = t.today - 30,
    gas_safety_cert_provide_later = false,
    electrical_cert_type = 0,
    eicr_expiry_date = t.today + 365,
    eic_issue_date = null,
    electrical_safety_cert_provide_later = false,
    epc_number = '0000-0000-0000-0000-0001',
    epc_expiry_date = t.today + 365,
    epc_energy_rating = 'C',
    epc_exemption_reason = null,
    epc_mees_exemption_reason = null,
    tenancy_started_before_epc_expiry = null,
    epc_provide_later = false
FROM (SELECT (current_timestamp AT TIME ZONE 'Europe/London')::date AS today) t;

-- Gas
UPDATE property_compliance SET has_gas_supply = false, gas_safety_cert_issue_date = null WHERE property_ownership_id = 6;
UPDATE property_compliance SET gas_safety_cert_provide_later = true, gas_safety_cert_issue_date = null WHERE property_ownership_id = 7;
UPDATE property_compliance SET has_gas_supply = null, gas_safety_cert_issue_date = null WHERE property_ownership_id = 8;
UPDATE property_compliance SET gas_safety_cert_issue_date = null WHERE property_ownership_id = 9;
UPDATE property_compliance SET gas_safety_cert_issue_date = t.today - interval '15 months'
FROM (SELECT (current_timestamp AT TIME ZONE 'Europe/London')::date AS today) t
WHERE property_ownership_id IN (10, 26);

-- Electrical (EICR = 0, EIC = 1)
UPDATE property_compliance SET electrical_safety_cert_provide_later = true, electrical_cert_type = null, eicr_expiry_date = null
WHERE property_ownership_id = 11;
UPDATE property_compliance SET electrical_cert_type = 1, eicr_expiry_date = null, eic_issue_date = t.today - interval '1 year'
FROM (SELECT (current_timestamp AT TIME ZONE 'Europe/London')::date AS today) t
WHERE property_ownership_id = 12;
UPDATE property_compliance SET electrical_cert_type = 1, eicr_expiry_date = null, eic_issue_date = t.today - interval '6 years'
FROM (SELECT (current_timestamp AT TIME ZONE 'Europe/London')::date AS today) t
WHERE property_ownership_id = 13;
UPDATE property_compliance SET eicr_expiry_date = t.today - 30
FROM (SELECT (current_timestamp AT TIME ZONE 'Europe/London')::date AS today) t
WHERE property_ownership_id = 14;
UPDATE property_compliance SET eicr_expiry_date = t.today
FROM (SELECT (current_timestamp AT TIME ZONE 'Europe/London')::date AS today) t
WHERE property_ownership_id = 15;
UPDATE property_compliance SET electrical_cert_type = null, eicr_expiry_date = null WHERE property_ownership_id = 16;

-- EPC
UPDATE property_compliance SET epc_provide_later = true, epc_number = null, epc_expiry_date = null, epc_energy_rating = null
WHERE property_ownership_id = 17;
UPDATE property_compliance SET epc_number = null, epc_expiry_date = null, epc_energy_rating = null WHERE property_ownership_id = 18;
UPDATE property_compliance SET epc_number = null, epc_expiry_date = null, epc_energy_rating = null, epc_exemption_reason = 0
WHERE property_ownership_id = 19;
UPDATE property_compliance SET epc_expiry_date = t.today - 30
FROM (SELECT (current_timestamp AT TIME ZONE 'Europe/London')::date AS today) t
WHERE property_ownership_id = 20;
UPDATE property_compliance SET epc_expiry_date = t.today
FROM (SELECT (current_timestamp AT TIME ZONE 'Europe/London')::date AS today) t
WHERE property_ownership_id = 21;
UPDATE property_compliance SET epc_energy_rating = 'F' WHERE property_ownership_id = 22;
UPDATE property_compliance SET epc_energy_rating = 'F', epc_expiry_date = t.today - 30, tenancy_started_before_epc_expiry = true
FROM (SELECT (current_timestamp AT TIME ZONE 'Europe/London')::date AS today) t
WHERE property_ownership_id = 23;
UPDATE property_compliance SET epc_energy_rating = 'F', epc_mees_exemption_reason = 0 WHERE property_ownership_id = 24;
UPDATE property_compliance SET epc_energy_rating = 'g' WHERE property_ownership_id = 25;
