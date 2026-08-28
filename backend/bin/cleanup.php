<?php
declare(strict_types=1);

use Dotenv\Dotenv;
use Scvbt\Config\Database;

require dirname(__DIR__) . '/vendor/autoload.php';

$root = dirname(__DIR__);
if (is_file($root . '/.env')) {
    Dotenv::createImmutable($root)->safeLoad();
}

$pdo = (new Database())->pdo();
$statements = [
    'expired OTPs' => "DELETE FROM email_otps WHERE expires_at < UTC_TIMESTAMP() AND (used_at IS NOT NULL OR expires_at < UTC_TIMESTAMP() - INTERVAL 1 DAY)",
    'expired reset tokens' => "DELETE FROM password_reset_tokens WHERE expires_at < UTC_TIMESTAMP() - INTERVAL 1 DAY",
    'expired refresh tokens' => "DELETE FROM refresh_tokens WHERE expires_at < UTC_TIMESTAMP() - INTERVAL 7 DAY OR revoked_at < UTC_TIMESTAMP() - INTERVAL 30 DAY",
    'old rate limits' => "DELETE FROM rate_limits WHERE updated_at < UTC_TIMESTAMP() - INTERVAL 1 DAY",
    'old idempotency keys' => "DELETE FROM idempotency_keys WHERE created_at < UTC_TIMESTAMP() - INTERVAL 30 DAY",
];

foreach ($statements as $label => $sql) {
    $count = $pdo->exec($sql);
    fwrite(STDOUT, sprintf("Removed %d %s.\n", $count === false ? 0 : $count, $label));
}

$cutoff = time() - (24 * 60 * 60);
foreach (glob($root . '/storage/uploads/*') ?: [] as $path) {
    if (is_file($path) && filemtime($path) !== false && filemtime($path) < $cutoff) {
        unlink($path);
    }
}
