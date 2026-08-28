CREATE TABLE certificates (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, uuid CHAR(36) NOT NULL UNIQUE, student_user_id BIGINT UNSIGNED NULL,
  university_user_id BIGINT UNSIGNED NOT NULL, student_name VARCHAR(120) NOT NULL, roll_number VARCHAR(64) NOT NULL,
  degree VARCHAR(180) NOT NULL, programme VARCHAR(180) NULL, grade VARCHAR(100) NOT NULL, passing_year SMALLINT UNSIGNED NOT NULL,
  certificate_type VARCHAR(50) NOT NULL DEFAULT 'Degree Certificate',
  canonical_data TEXT NOT NULL, certificate_hash CHAR(66) NOT NULL UNIQUE,
  status ENUM('PENDING','CONFIRMED','REVOKED','FAILED') NOT NULL DEFAULT 'PENDING', issued_at DATETIME NULL,
  revoked_at DATETIME NULL, revocation_reason VARCHAR(500) NULL, pending_revocation_reason VARCHAR(500) NULL,
  blockchain_network VARCHAR(80) NOT NULL, chain_id BIGINT UNSIGNED NOT NULL, contract_address CHAR(42) NOT NULL,
  transaction_hash CHAR(66) NULL UNIQUE, revocation_transaction_hash CHAR(66) NULL UNIQUE, block_number BIGINT UNSIGNED NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_certificate_student FOREIGN KEY (student_user_id) REFERENCES users(id) ON DELETE SET NULL,
  CONSTRAINT fk_certificate_university FOREIGN KEY (university_user_id) REFERENCES users(id) ON DELETE RESTRICT,
  INDEX idx_certificate_student_created (student_user_id, created_at), INDEX idx_certificate_university_created (university_user_id, created_at),
  INDEX idx_certificate_roll (roll_number), INDEX idx_certificate_status (status), INDEX idx_certificate_year (passing_year)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE certificate_transactions (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, certificate_id BIGINT UNSIGNED NOT NULL,
  type ENUM('ISSUANCE','REVOCATION') NOT NULL, transaction_hash CHAR(66) NOT NULL UNIQUE,
  state ENUM('BROADCAST','CONFIRMING','CONFIRMED','FAILED') NOT NULL DEFAULT 'BROADCAST', block_number BIGINT UNSIGNED NULL,
  confirmations INT UNSIGNED NOT NULL DEFAULT 0, failure_reason VARCHAR(255) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_transaction_certificate FOREIGN KEY (certificate_id) REFERENCES certificates(id) ON DELETE CASCADE,
  INDEX idx_transaction_certificate (certificate_id, type, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE certificate_events (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, certificate_id BIGINT UNSIGNED NOT NULL,
  event_type ENUM('CREATED','HASH_GENERATED','BLOCKCHAIN_CONFIRMED','VERIFIED','REVOCATION_REQUESTED','REVOKED','FAILED') NOT NULL,
  public_message VARCHAR(255) NOT NULL, reference_value VARCHAR(255) NULL, occurred_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_event_certificate FOREIGN KEY (certificate_id) REFERENCES certificates(id) ON DELETE CASCADE,
  INDEX idx_event_certificate (certificate_id, occurred_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE certificate_verifications (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, certificate_id BIGINT UNSIGNED NULL,
  verification_method ENUM('HASH','ROLL_NUMBER','QR') NOT NULL, result ENUM('VALID','REVOKED','NOT_FOUND') NOT NULL,
  verified_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, ip_hash CHAR(64) NULL, authenticated_user_id BIGINT UNSIGNED NULL,
  CONSTRAINT fk_verification_certificate FOREIGN KEY (certificate_id) REFERENCES certificates(id) ON DELETE SET NULL,
  CONSTRAINT fk_verification_user FOREIGN KEY (authenticated_user_id) REFERENCES users(id) ON DELETE SET NULL,
  INDEX idx_verification_certificate (certificate_id, verified_at), INDEX idx_verification_user (authenticated_user_id, verified_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE idempotency_keys (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, user_id BIGINT UNSIGNED NOT NULL, idempotency_key VARCHAR(100) NOT NULL,
  request_hash CHAR(64) NOT NULL, resource_uuid CHAR(36) NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_idempotency_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  UNIQUE KEY uq_idempotency_user_key (user_id, idempotency_key), INDEX idx_idempotency_cleanup (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
