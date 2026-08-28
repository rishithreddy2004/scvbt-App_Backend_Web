CREATE TABLE IF NOT EXISTS notifications (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, uuid CHAR(36) NOT NULL UNIQUE, user_id BIGINT UNSIGNED NOT NULL,
  type ENUM('CERTIFICATE_ISSUED','CERTIFICATE_VERIFIED','CERTIFICATE_REVOKED','TRANSACTION_CONFIRMED','SYSTEM') NOT NULL,
  title VARCHAR(160) NOT NULL, message VARCHAR(500) NOT NULL, related_entity_type VARCHAR(60) NULL, related_entity_uuid CHAR(36) NULL,
  read_at DATETIME NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  INDEX idx_notification_user_created (user_id, created_at), INDEX idx_notification_unread (user_id, read_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS notification_preferences (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, user_id BIGINT UNSIGNED NOT NULL UNIQUE,
  certificate_issued BOOLEAN NOT NULL DEFAULT TRUE, certificate_verified BOOLEAN NOT NULL DEFAULT TRUE,
  certificate_revoked BOOLEAN NOT NULL DEFAULT TRUE, network_activity BOOLEAN NOT NULL DEFAULT TRUE,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_preferences_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS authorized_issuers (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, uuid CHAR(36) NOT NULL UNIQUE, university_user_id BIGINT UNSIGNED NOT NULL,
  institution_name VARCHAR(180) NOT NULL, wallet_address CHAR(42) NOT NULL, status ENUM('PENDING','ACTIVE','REVOKED') NOT NULL DEFAULT 'PENDING',
  authorization_tx_hash CHAR(66) NULL, authorized_at DATETIME NULL, revoked_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_issuer_university FOREIGN KEY (university_user_id) REFERENCES users(id) ON DELETE CASCADE,
  UNIQUE KEY uq_university_wallet (university_user_id, wallet_address), INDEX idx_issuer_status (university_user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS certificate_batches (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, uuid CHAR(36) NOT NULL UNIQUE, university_user_id BIGINT UNSIGNED NOT NULL,
  source_file_name VARCHAR(255) NULL, total_count INT UNSIGNED NOT NULL DEFAULT 0, completed_count INT UNSIGNED NOT NULL DEFAULT 0,
  failed_count INT UNSIGNED NOT NULL DEFAULT 0, status ENUM('VALIDATED','PROCESSING','COMPLETED','PARTIAL','FAILED') NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_batch_university FOREIGN KEY (university_user_id) REFERENCES users(id) ON DELETE CASCADE,
  INDEX idx_batch_university_created (university_user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS certificate_batch_items (
  id BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY, batch_id BIGINT UNSIGNED NOT NULL, source_row_number INT UNSIGNED NOT NULL,
  certificate_id BIGINT UNSIGNED NULL, status ENUM('VALID','INVALID','CREATED','FAILED') NOT NULL,
  error_message VARCHAR(500) NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_batch_item_batch FOREIGN KEY (batch_id) REFERENCES certificate_batches(id) ON DELETE CASCADE,
  CONSTRAINT fk_batch_item_certificate FOREIGN KEY (certificate_id) REFERENCES certificates(id) ON DELETE SET NULL,
  UNIQUE KEY uq_batch_row (batch_id, source_row_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
