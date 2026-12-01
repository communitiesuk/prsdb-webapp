ALTER TABLE property_compliance RENAME COLUMN epc_url TO epc_number;
ALTER TABLE property_compliance_aud RENAME COLUMN epc_url TO epc_number;

UPDATE property_compliance
SET epc_number = REPLACE(epc_number, 'https://find-energy-certificate-staging.digital.communities.gov.uk/energy-certificate/', '')
WHERE epc_number IS NOT NULL;

UPDATE property_compliance_aud
SET epc_number = REPLACE(epc_number, 'https://find-energy-certificate-staging.digital.communities.gov.uk/energy-certificate/', '')
WHERE epc_number IS NOT NULL;
