\set ON_ERROR_STOP on
\set QUIET on
\set VERBOSITY terse
\set SHOW_CONTEXT never

\if :{?reg_num}
\else
    \set reg_num ''
\endif

\if :{?confirm}
\else
    \set confirm no
\endif

BEGIN;

CREATE TEMP TABLE target ON COMMIT DROP AS
WITH input AS (
    SELECT upper(regexp_replace(:'reg_num', '[^A-Za-z0-9]', '', 'g')) AS reg
),
decoded AS (
    SELECT left(reg, 1) || '-' || substr(reg, 2, 4) || '-' || substr(reg, 6, 4) AS display,
           reg ~ '^[PL][CDFGHJKMNPQRSTVWXYZ2345679]{8}$'                         AS is_valid,
           CASE left(reg, 1) WHEN 'P' THEN 0 WHEN 'L' THEN 1 END                 AS type,
           (SELECT sum((strpos('CDFGHJKMNPQRSTVWXYZ2345679', substr(reg, i, 1)) - 1) * 26::NUMERIC ^ (9 - i)) -- pragma: allowlist secret
            FROM generate_series(2, 9) AS i)::BIGINT                              AS number
    FROM input
)
SELECT d.display, d.is_valid, p.id AS property_id, l.id AS landlord_id
FROM decoded d
         LEFT JOIN registration_number r ON r.number = d.number AND r.type = d.type
         LEFT JOIN property_ownership p ON p.registration_number_id = r.id AND r.type = 0
         LEFT JOIN landlord l ON l.registration_number_id = r.id AND r.type = 1;

DO
$$
    DECLARE
        t RECORD;
    BEGIN
        SELECT * INTO t FROM target;

        IF NOT t.is_valid THEN
            RAISE EXCEPTION 'Pass a P- or L- registration number, e.g. psql -v reg_num=P-XXXX-XXXX -f delete-mistaken-registration.sql';
        END IF;
        IF t.property_id IS NULL AND t.landlord_id IS NULL THEN
            RAISE EXCEPTION 'No record found for %', t.display;
        END IF;

        PERFORM 1 FROM property_ownership WHERE id = t.property_id FOR UPDATE;
        PERFORM 1 FROM landlord WHERE id = t.landlord_id FOR UPDATE;

        IF (SELECT count(*) FROM ownership_link WHERE landlordship_id = t.property_id) > 1 THEN
            RAISE EXCEPTION 'Property % has more than one landlord. Remove the other landlords in the app first.', t.display;
        END IF;
        IF EXISTS (SELECT 1 FROM ownership_link WHERE landlord_id = t.landlord_id) THEN
            RAISE EXCEPTION 'Landlord % still has properties. Delete each with its own P- run, or remove the landlord from it in the app, first.', t.display;
        END IF;
        IF (SELECT count(*) FROM organisational_landlord_user WHERE organisation_landlord_id = t.landlord_id) > 1 THEN
            RAISE EXCEPTION 'Organisation % has more than one user. Remove the other users in the app first.', t.display;
        END IF;
    END
$$;

SELECT property_id IS NOT NULL AS is_property, property_id, landlord_id FROM target \gset

\if :is_property
    \echo 'Property to delete:'
    SELECT t.display                                                 AS registration_number,
           p.single_line_address                                     AS address,
           p.is_active,
           p.created_date::DATE                                      AS registered,
           coalesce(l.individual_name, l.organisation_landlord_name) AS landlord
    FROM target t
             JOIN property_ownership p ON p.id = t.property_id
             LEFT JOIN ownership_link o ON o.landlordship_id = p.id
             LEFT JOIN landlord l ON l.id = o.landlord_id;

    CREATE TEMP TABLE compliance_ids ON COMMIT DROP AS
    SELECT id FROM property_compliance WHERE property_ownership_id = :property_id
    UNION
    SELECT id FROM property_compliance_aud WHERE property_ownership_id = :property_id;

    CREATE TEMP TABLE file_upload_ids ON COMMIT DROP AS
    SELECT gas_safety_file_uploads_id AS id FROM gas_safety_uploads WHERE property_compliance_id IN (SELECT id FROM compliance_ids)
    UNION
    SELECT gas_safety_file_uploads_id FROM gas_safety_uploads_aud WHERE property_compliance_id IN (SELECT id FROM compliance_ids)
    UNION
    SELECT electrical_safety_file_uploads_id FROM electrical_safety_uploads WHERE property_compliance_id IN (SELECT id FROM compliance_ids)
    UNION
    SELECT electrical_safety_file_uploads_id FROM electrical_safety_uploads_aud WHERE property_compliance_id IN (SELECT id FROM compliance_ids);

    CREATE TEMP TABLE license_ids ON COMMIT DROP AS
    SELECT license_id AS id FROM property_ownership WHERE id = :property_id AND license_id IS NOT NULL
    UNION
    SELECT license_id FROM property_ownership_aud WHERE id = :property_id AND license_id IS NOT NULL;

    CREATE TEMP TABLE property_manager_ids ON COMMIT DROP AS
    SELECT property_manager_id AS id FROM property_ownership WHERE id = :property_id AND property_manager_id IS NOT NULL
    UNION
    SELECT property_manager_id FROM property_ownership_aud WHERE id = :property_id AND property_manager_id IS NOT NULL;

    CREATE TEMP TABLE address_ids ON COMMIT DROP AS
    SELECT unnest(ARRAY [address_id, correspondence_address_id]) AS id FROM property_ownership WHERE id = :property_id;

    \echo 'Payments to keep, detached from the property (for refunds):'
    SELECT payment_id,
           reference,
           to_char(amount_in_pence / 100.0, 'FM999990.00')                                                                AS amount_gbp,
           (ARRAY ['CREATED', 'CAPTURABLE', 'SUCCEEDED', 'FAILED', 'CANCELLED', 'MANUAL_INTERVENTION', 'CANCELLING'])[status + 1] AS status,
           payment_created_at
    FROM payment
    WHERE associated_property_id = :property_id
    ORDER BY payment_created_at;

    \echo 'Certificate uploads to delete manually from S3:'
    SELECT object_key, version_id, (ARRAY ['QUARANTINED', 'SCANNED', 'DELETED'])[status + 1] AS status
    FROM file_upload
    WHERE id IN (SELECT id FROM file_upload_ids);

    \echo 'Rows deleted or updated:'
    DELETE FROM gas_safety_uploads WHERE property_compliance_id IN (SELECT id FROM compliance_ids);
    \echo '  gas_safety_uploads' :ROW_COUNT
    DELETE FROM electrical_safety_uploads WHERE property_compliance_id IN (SELECT id FROM compliance_ids);
    \echo '  electrical_safety_uploads' :ROW_COUNT
    DELETE FROM virus_scan_callback WHERE file_upload_id IN (SELECT id FROM file_upload_ids);
    \echo '  virus_scan_callback' :ROW_COUNT
    DELETE FROM file_upload WHERE id IN (SELECT id FROM file_upload_ids);
    \echo '  file_upload' :ROW_COUNT
    DELETE FROM property_compliance WHERE property_ownership_id = :property_id;
    \echo '  property_compliance' :ROW_COUNT
    DELETE FROM joint_landlord_invitation WHERE registered_propertyid = :property_id;
    \echo '  joint_landlord_invitation' :ROW_COUNT
    UPDATE payment SET associated_property_id = NULL WHERE associated_property_id = :property_id;
    \echo '  payment (detached)' :ROW_COUNT
    DELETE FROM property_ownership WHERE id = :property_id;
    \echo '  property_ownership (with its ownership links, freeholders, superior landlords and letting agent access)' :ROW_COUNT
    DELETE FROM license WHERE id IN (SELECT id FROM license_ids);
    \echo '  license' :ROW_COUNT
    DELETE FROM property_manager WHERE id IN (SELECT id FROM property_manager_ids);
    \echo '  property_manager' :ROW_COUNT
    DELETE FROM address WHERE id IN (SELECT id FROM address_ids) AND uprn IS NULL;
    \echo '  address (manually entered)' :ROW_COUNT

    DELETE FROM property_ownership_aud WHERE id = :property_id;
    \echo '  property_ownership_aud' :ROW_COUNT
    DELETE FROM ownership_link_aud WHERE landlordship_id = :property_id;
    \echo '  ownership_link_aud' :ROW_COUNT
    DELETE FROM property_compliance_aud WHERE id IN (SELECT id FROM compliance_ids);
    \echo '  property_compliance_aud' :ROW_COUNT
    DELETE FROM gas_safety_uploads_aud WHERE property_compliance_id IN (SELECT id FROM compliance_ids);
    \echo '  gas_safety_uploads_aud' :ROW_COUNT
    DELETE FROM electrical_safety_uploads_aud WHERE property_compliance_id IN (SELECT id FROM compliance_ids);
    \echo '  electrical_safety_uploads_aud' :ROW_COUNT
    DELETE FROM file_upload_aud WHERE id IN (SELECT id FROM file_upload_ids);
    \echo '  file_upload_aud' :ROW_COUNT
    DELETE FROM license_aud WHERE id IN (SELECT id FROM license_ids);
    \echo '  license_aud' :ROW_COUNT
    DELETE FROM property_manager_aud WHERE id IN (SELECT id FROM property_manager_ids);
    \echo '  property_manager_aud' :ROW_COUNT
    DELETE FROM freeholder_aud WHERE property_ownership_id = :property_id;
    \echo '  freeholder_aud' :ROW_COUNT
    DELETE FROM superior_landlord_aud WHERE property_ownership_id = :property_id;
    \echo '  superior_landlord_aud' :ROW_COUNT
    DELETE FROM joint_landlord_invitation_aud WHERE registered_propertyid = :property_id;
    \echo '  joint_landlord_invitation_aud' :ROW_COUNT
    DELETE FROM letting_agent_access_aud WHERE property_ownership_id = :property_id;
    \echo '  letting_agent_access_aud' :ROW_COUNT
    DELETE FROM page_view_audit WHERE record_type = 1 AND record_id = :property_id;
    \echo '  page_view_audit' :ROW_COUNT
\else
    \echo 'Landlord to delete:'
    SELECT t.display                                                 AS registration_number,
           CASE l.landlord_type WHEN 1 THEN 'organisational' ELSE 'individual' END AS type,
           coalesce(l.individual_name, l.organisation_landlord_name) AS name,
           coalesce(l.individual_email, l.organisation_email)        AS email,
           l.is_active,
           l.created_date::DATE                                      AS registered
    FROM target t
             JOIN landlord l ON l.id = t.landlord_id;

    CREATE TEMP TABLE address_ids ON COMMIT DROP AS
    SELECT unnest(ARRAY [individual_address_id, organisation_address_id, organisation_lead_trustee_address_id]) AS id
    FROM landlord
    WHERE id = :landlord_id
    UNION
    SELECT address_id FROM organisation_governing_body_member WHERE organisation_landlord_id = :landlord_id;

    CREATE TEMP TABLE landlord_users ON COMMIT DROP AS
    SELECT u.id,
           EXISTS (SELECT 1 FROM local_council_user c WHERE c.subject_identifier = u.id)
               OR EXISTS (SELECT 1 FROM system_operator s WHERE s.subject_identifier = u.id) AS kept_for_other_role
    FROM (SELECT individual_subject_identifier AS id FROM landlord WHERE id = :landlord_id AND individual_subject_identifier IS NOT NULL
          UNION
          SELECT subject_identifier FROM organisational_landlord_user WHERE organisation_landlord_id = :landlord_id) AS u;

    \echo 'User accounts (deleted unless kept as a local council user or system operator):'
    SELECT * FROM landlord_users;

    \echo 'Payments to keep, made by the user accounts being deleted (for refunds):'
    SELECT payment_id,
           reference,
           to_char(amount_in_pence / 100.0, 'FM999990.00')                                                                AS amount_gbp,
           (ARRAY ['CREATED', 'CAPTURABLE', 'SUCCEEDED', 'FAILED', 'CANCELLED', 'MANUAL_INTERVENTION', 'CANCELLING'])[status + 1] AS status,
           payment_created_at
    FROM payment
    WHERE paying_user_id IN (SELECT id FROM landlord_users WHERE NOT kept_for_other_role)
    ORDER BY payment_created_at;

    \echo 'Rows deleted:'
    DELETE FROM organisational_landlord_user WHERE organisation_landlord_id = :landlord_id;
    \echo '  organisational_landlord_user' :ROW_COUNT
    DELETE FROM landlord WHERE id = :landlord_id;
    \echo '  landlord (with its governing body members and organisation invitations)' :ROW_COUNT
    DELETE FROM address WHERE id IN (SELECT id FROM address_ids) AND uprn IS NULL;
    \echo '  address (manually entered)' :ROW_COUNT
    DELETE FROM saved_journey_state WHERE subject_identifier IN (SELECT id FROM landlord_users WHERE NOT kept_for_other_role);
    \echo '  saved_journey_state (with any in-progress properties)' :ROW_COUNT
    DELETE FROM prsdb_user WHERE id IN (SELECT id FROM landlord_users WHERE NOT kept_for_other_role);
    \echo '  prsdb_user' :ROW_COUNT

    DELETE FROM landlord_aud WHERE id = :landlord_id;
    \echo '  landlord_aud' :ROW_COUNT
    DELETE FROM organisation_governing_body_member_aud WHERE organisation_landlord_id = :landlord_id;
    \echo '  organisation_governing_body_member_aud' :ROW_COUNT
    DELETE FROM organisational_landlord_user_aud WHERE organisation_landlord_id = :landlord_id;
    \echo '  organisational_landlord_user_aud' :ROW_COUNT
    DELETE FROM organisational_landlord_invitation_aud WHERE organisation_landlord_id = :landlord_id;
    \echo '  organisational_landlord_invitation_aud' :ROW_COUNT
    DELETE FROM page_view_audit WHERE record_type = 0 AND record_id = :landlord_id;
    \echo '  page_view_audit' :ROW_COUNT
\endif

\if :confirm
    COMMIT;
    \echo 'DELETED: the changes above have been committed.'
\else
    ROLLBACK;
    \echo 'DRY RUN: nothing has been deleted. Re-run with -v confirm=yes to delete.'
\endif
