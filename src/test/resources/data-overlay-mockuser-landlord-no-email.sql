-- Apply after data-local.sql to test the signed-in landlord's record without an email address.
UPDATE landlord
SET individual_email = NULL
WHERE individual_subject_identifier = 'urn:fdc:gov.uk:2022:UVWXY';
