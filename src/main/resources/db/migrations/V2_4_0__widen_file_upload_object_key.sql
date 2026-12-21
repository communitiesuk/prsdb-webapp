ALTER TABLE file_upload
    ALTER COLUMN object_key TYPE VARCHAR(1024);

ALTER TABLE file_upload_aud
    ALTER COLUMN object_key TYPE VARCHAR(1024);
