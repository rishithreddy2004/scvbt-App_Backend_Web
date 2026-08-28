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
$pdo->exec("CREATE TABLE IF NOT EXISTS schema_migrations (
    version VARCHAR(190) NOT NULL PRIMARY KEY,
    applied_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci");

$files = glob($root . '/database/migrations/*.sql') ?: [];
sort($files, SORT_STRING);
$applied = $pdo->prepare('SELECT COUNT(*) FROM schema_migrations WHERE version = :version');
$record = $pdo->prepare('INSERT INTO schema_migrations (version) VALUES (:version)');

foreach ($files as $file) {
    $version = basename($file);
    $applied->execute(['version' => $version]);
    if ((int) $applied->fetchColumn() > 0) {
        fwrite(STDOUT, "skip {$version}\n");
        continue;
    }

    $sql = file_get_contents($file);
    if ($sql === false || trim($sql) === '') {
        throw new RuntimeException("Migration is empty or unreadable: {$version}");
    }

    try {
        $pdo->exec($sql);
        $record->execute(['version' => $version]);
        fwrite(STDOUT, "apply {$version}\n");
    } catch (Throwable $error) {
        throw $error;
    }
}

fwrite(STDOUT, "Migrations complete.\n");
