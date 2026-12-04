CREATE INDEX IF NOT EXISTS idx_ownership_link_landlordship_id ON ownership_link (landlordship_id);

CREATE INDEX IF NOT EXISTS idx_gas_safety_uploads_property_compliance_id ON gas_safety_uploads (property_compliance_id);
CREATE INDEX IF NOT EXISTS idx_electrical_safety_uploads_property_compliance_id ON electrical_safety_uploads (property_compliance_id);

CREATE INDEX IF NOT EXISTS idx_payment_associated_property_id ON payment (associated_property_id);
CREATE INDEX IF NOT EXISTS idx_payment_associated_incomplete_property ON payment (associated_incomplete_property_user_id, associated_incomplete_property_saved_journey_state_id);

CREATE INDEX IF NOT EXISTS idx_saved_journey_state_subject_identifier ON saved_journey_state (subject_identifier);

CREATE INDEX IF NOT EXISTS idx_joint_landlord_invitation_registered_propertyid ON joint_landlord_invitation (registered_propertyid);

CREATE INDEX IF NOT EXISTS idx_landlord_individual_address_id ON landlord (individual_address_id);
CREATE INDEX IF NOT EXISTS idx_landlord_organisation_address_id ON landlord (organisation_address_id);
CREATE INDEX IF NOT EXISTS idx_landlord_organisation_lead_trustee_address_id ON landlord (organisation_lead_trustee_address_id);
CREATE INDEX IF NOT EXISTS idx_organisation_governing_body_member_address_id ON organisation_governing_body_member (address_id);
CREATE INDEX IF NOT EXISTS idx_property_ownership_address_id ON property_ownership (address_id);
CREATE INDEX IF NOT EXISTS idx_property_ownership_correspondence_address_id ON property_ownership (correspondence_address_id);

CREATE INDEX IF NOT EXISTS idx_virus_scan_callback_file_upload_id ON virus_scan_callback (file_upload_id);

CREATE INDEX IF NOT EXISTS idx_organisation_governing_body_member_organisation_landlord_id ON organisation_governing_body_member (organisation_landlord_id);
