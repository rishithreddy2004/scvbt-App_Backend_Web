<?php
declare(strict_types=1);
namespace Scvbt\Security;

use PDO;
use Scvbt\Config\Database;
use Scvbt\Exceptions\ApiException;

final class RateLimiter
{
    private Database $database;
    public function __construct(Database $database) { $this->database = $database; }
    public function hit(string $action, string $subject, int $limit, int $windowSeconds): void
    {
        $pdo = $this->database->pdo(); $hash = hash('sha256', strtolower(trim($subject))); $window = gmdate('Y-m-d H:i:s', intdiv(time(), $windowSeconds) * $windowSeconds);
        $sql = 'INSERT INTO rate_limits (action_key, subject_hash, window_started_at, attempt_count) VALUES (:action, :subject, :window, 1) ON DUPLICATE KEY UPDATE attempt_count = LAST_INSERT_ID(attempt_count + 1)';
        $statement = $pdo->prepare($sql); $statement->execute(['action' => $action, 'subject' => $hash, 'window' => $window]);
        $count = $statement->rowCount() === 1 ? 1 : (int) $pdo->lastInsertId();
        if ($count > $limit) throw new ApiException('Too many requests. Try again later.', 429);
    }
}
