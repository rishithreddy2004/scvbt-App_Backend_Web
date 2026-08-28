ALTER TABLE student_profiles
    ADD COLUMN encrypted_private_key TEXT NULL AFTER wallet_address;

ALTER TABLE university_profiles
    ADD COLUMN encrypted_private_key TEXT NULL AFTER wallet_address;
