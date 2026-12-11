-- Moves inactive property 59 (which needs a payment to reactivate) from the mock user (landlord 1) to landlord 2, so a
-- system operator (the mock user) can act as landlord 2 to reactivate it. Landlord 2 was first linked to a property on
-- the same date as landlord 1, so their anniversary matches and reactivating still requires payment.
-- Apply on top of data-local.sql.

UPDATE ownership_link
SET landlord_id = 2
WHERE landlordship_id = 59;
