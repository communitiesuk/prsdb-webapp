-- Seed data for DeleteMistakenRegistrationScriptTests, applied to an empty migrated database.
-- Registration numbers 1 to 8 are P-CCCC-CCCD, P-CCCC-CCCF, L-CCCC-CCCG, L-CCCC-CCCH, L-CCCC-CCCJ, L-CCCC-CCCK,
-- L-CCCC-CCCM and L-CCCC-CCCN.

INSERT INTO prsdb_user (id)
VALUES ('owner'),
       ('co-owner'),
       ('individual'),
       ('council-user'),
       ('org-user'),
       ('first-team-user'),
       ('second-team-user');

INSERT INTO local_council_user (subject_identifier, name, email, local_council_id)
VALUES ('council-user', 'Council User', 'council-user@example.com', 1);

INSERT INTO registration_number (id, number, type)
VALUES (1, 1, 0),
       (2, 2, 0),
       (3, 3, 1),
       (4, 4, 1),
       (5, 5, 1),
       (6, 6, 1),
       (7, 7, 1),
       (8, 8, 1);

INSERT INTO address (id, uprn, single_line_address, postcode)
VALUES (1, NULL, '1 Manual Street, AA1 1AA', 'AA1 1AA'),
       (2, 100000000002, '2 Lookup Road, AA1 1AB', 'AA1 1AB'),
       (3, 100000000003, '3 Lookup Road, AA1 1AC', 'AA1 1AC'),
       (4, NULL, '4 Manual Street, AA1 1AD', 'AA1 1AD'),
       (5, NULL, '5 Manual Street, AA1 1AE', 'AA1 1AE'),
       (6, NULL, '6 Manual Street, AA1 1AF', 'AA1 1AF');

INSERT INTO landlord (id, landlord_type, registration_number_id, individual_subject_identifier, individual_name,
                      individual_email, individual_phone_number, individual_address_id)
VALUES (1, 0, 3, 'owner', 'Owner', 'owner@example.com', '01234567890', 2),
       (2, 0, 4, 'co-owner', 'Co-owner', 'co-owner@example.com', '01234567890', 2),
       (3, 0, 5, 'individual', 'Individual', 'individual@example.com', '01234567890', 4),
       (4, 0, 6, 'council-user', 'Council User', 'council-user@example.com', '01234567890', 2);

INSERT INTO landlord (id, landlord_type, registration_number_id, organisation_landlord_name, organisation_email,
                      organisation_address_id, organisation_lead_trustee_address_id)
VALUES (5, 1, 7, 'One User Organisation', 'one-user@example.com', 2, 5),
       (6, 1, 8, 'Two User Organisation', 'two-user@example.com', 2, NULL);

INSERT INTO organisational_landlord_user (id, organisation_landlord_id, subject_identifier, name, email, role)
VALUES (1, 5, 'org-user', 'Org User', 'org-user@example.com', 0),
       (2, 6, 'first-team-user', 'First Team User', 'first-team-user@example.com', 0),
       (3, 6, 'second-team-user', 'Second Team User', 'second-team-user@example.com', 1);

INSERT INTO organisation_governing_body_member (id, organisation_landlord_id, type, name, date_of_birth, address_id)
VALUES (1, 5, 0, 'Board Member', '1980-01-01', 6);

INSERT INTO organisational_landlord_invitation (id, token, invited_email, organisation_landlord_id, role)
VALUES (1, gen_random_uuid(), 'org-invitee@example.com', 5, 1);

INSERT INTO license (id, license_type, license_number)
VALUES (2, 0, 'CURRENT-LICENCE');

INSERT INTO property_manager (id, name, email)
VALUES (1, 'Property Manager', 'manager@example.com');

INSERT INTO property_ownership (id, is_active, ownership_type, registration_number_id, property_build_type, address_id,
                                correspondence_email, correspondence_address_id, renewal_date, paid_for_until,
                                license_id, property_manager_id)
VALUES (1, true, 0, 1, 0, 1, 'owner@example.com', 2, '2027-01-01', '2027-01-01', 2, 1),
       (2, true, 0, 2, 0, 3, 'owner@example.com', 2, '2027-01-01', '2027-01-01', NULL, NULL);

INSERT INTO ownership_link (created_date, landlord_id, landlordship_id)
VALUES (now(), 1, 1),
       (now(), 1, 2),
       (now(), 2, 2);

INSERT INTO freeholder (id, property_ownership_id, name, email)
VALUES (1, 1, 'Freeholder', 'freeholder@example.com');

INSERT INTO letting_agent_access (id, token, invited_email, property_ownership_id)
VALUES (1, gen_random_uuid(), 'agent@example.com', 1);

INSERT INTO joint_landlord_invitation (id, token, invited_email, registered_propertyid, inviting_landlord_name)
VALUES (1, gen_random_uuid(), 'joint-invitee@example.com', 1, 'Owner');

INSERT INTO property_compliance (id, property_ownership_id)
VALUES (1, 1);

INSERT INTO file_upload (id, status, object_key, e_tag, extension)
VALUES (1, 1, 'gas-certificate', 'etag', 'pdf');

INSERT INTO gas_safety_uploads (property_compliance_id, gas_safety_file_uploads_id)
VALUES (1, 1);

INSERT INTO virus_scan_callback (created_date, encoded_callback_data, file_upload_id)
VALUES (now(), 'callback', 1);

INSERT INTO reminder_email_sent (id)
VALUES (1);

INSERT INTO saved_journey_state (id, created_date, journey_id, serialized_state, subject_identifier, reminder_email_sent_id)
VALUES (1, now(), 'in-progress-property', '{}', 'individual', 1);

INSERT INTO landlord_incomplete_properties (saved_journey_state_id, user_id)
VALUES (1, 'individual');

INSERT INTO payment (payment_id, created_date, amount_in_pence, reference, payment_created_at, for_period_ending, status,
                     quote_date, paying_user_id, associated_property_id, associated_incomplete_property_user_id,
                     associated_incomplete_property_saved_journey_state_id)
VALUES ('property-payment', now(), 6500, 'REF-1', now(), '2027-01-01', 2, current_date, 'owner', 1, NULL, NULL),
       ('in-progress-payment', now(), 6500, 'REF-2', now(), '2027-01-01', 2, current_date, 'individual', NULL, 'individual', 1);

INSERT INTO page_view_audit (record_type, record_id, viewer_role)
VALUES (1, 1, 0),
       (0, 1, 1),
       (0, 3, 1);

INSERT INTO audit_revision (id)
VALUES (1),
       (2),
       (3),
       (4);

INSERT INTO property_ownership_aud (id, rev, revtype, address_id, correspondence_address_id, license_id, property_manager_id)
VALUES (1, 1, 0, 1, 2, 1, 1),
       (1, 2, 1, 1, 2, 2, 1);

INSERT INTO ownership_link_aud (id, rev, revtype, landlord_id, landlordship_id)
VALUES (1, 1, 0, 1, 1);

INSERT INTO property_compliance_aud (id, rev, revtype, property_ownership_id)
VALUES (1, 1, 0, 1);

INSERT INTO gas_safety_uploads_aud (rev, revtype, property_compliance_id, gas_safety_file_uploads_id)
VALUES (1, 0, 1, 1);

INSERT INTO file_upload_aud (id, rev, revtype, object_key)
VALUES (1, 1, 0, 'gas-certificate');

INSERT INTO license_aud (id, rev, revtype, license_number)
VALUES (1, 1, 0, 'REPLACED-LICENCE'),
       (1, 2, 2, 'REPLACED-LICENCE'),
       (2, 2, 0, 'CURRENT-LICENCE');

INSERT INTO property_manager_aud (id, rev, revtype, name)
VALUES (1, 1, 0, 'Property Manager');

INSERT INTO freeholder_aud (id, rev, revtype, property_ownership_id)
VALUES (1, 1, 0, 1);

INSERT INTO joint_landlord_invitation_aud (id, rev, revtype, registered_propertyid)
VALUES (1, 1, 0, 1);

INSERT INTO letting_agent_access_aud (id, rev, revtype, property_ownership_id)
VALUES (1, 1, 0, 1);

INSERT INTO landlord_aud (id, rev, revtype, individual_name, individual_address_id, organisation_landlord_name)
VALUES (1, 1, 1, 'Owner', 2, NULL),
       (3, 3, 0, 'Individual', 4, NULL),
       (5, 4, 0, NULL, NULL, 'One User Organisation');

INSERT INTO organisation_governing_body_member_aud (id, rev, revtype, organisation_landlord_id, address_id)
VALUES (1, 4, 0, 5, 6);

INSERT INTO organisational_landlord_user_aud (id, rev, revtype, organisation_landlord_id)
VALUES (1, 4, 0, 5);

INSERT INTO organisational_landlord_invitation_aud (id, rev, revtype, organisation_landlord_id)
VALUES (1, 4, 0, 5);
