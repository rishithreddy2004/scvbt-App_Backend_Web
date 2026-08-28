<?php
declare(strict_types=1);
namespace Scvbt\Config;

use PDO;

final class Database
{
    private ?PDO $connection = null;
    public function pdo(): PDO
    {
        if ($this->connection !== null) return $this->connection;
        $dsn = sprintf('mysql:host=%s;port=%d;dbname=%s;charset=utf8mb4', Env::string('DB_HOST'), Env::int('DB_PORT', 3306), Env::string('DB_DATABASE'));
        return $this->connection = new PDO($dsn, Env::string('DB_USERNAME'), Env::string('DB_PASSWORD'), [PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION, PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC, PDO::ATTR_EMULATE_PREPARES => false]);
    }
}
