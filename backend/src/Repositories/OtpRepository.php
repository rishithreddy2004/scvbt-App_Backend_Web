<?php
declare(strict_types=1);
namespace Scvbt\Repositories;

use PDO;
use Scvbt\Config\Database;

final class OtpRepository
{
    private PDO $pdo;
    public function __construct(Database $database) { $this->pdo = $database->pdo(); }
    public function invalidate(int $userId, string $purpose): void
    { $statement = $this->pdo->prepare('UPDATE email_otps SET used_at = UTC_TIMESTAMP() WHERE user_id = :user AND purpose = :purpose AND used_at IS NULL'); $statement->execute(['user' => $userId, 'purpose' => $purpose]); }
    public function create(int $userId, string $hash, string $purpose, int $ttlSeconds): void
    { $statement = $this->pdo->prepare('INSERT INTO email_otps (user_id, otp_hash, purpose, expires_at) VALUES (:user, :hash, :purpose, DATE_ADD(UTC_TIMESTAMP(), INTERVAL :ttl SECOND))'); $statement->bindValue(':user', $userId, PDO::PARAM_INT); $statement->bindValue(':hash', $hash); $statement->bindValue(':purpose', $purpose); $statement->bindValue(':ttl', $ttlSeconds, PDO::PARAM_INT); $statement->execute(); }
    public function latestActive(int $userId, string $purpose, bool $lock = false): ?array
    { $statement = $this->pdo->prepare('SELECT * FROM email_otps WHERE user_id = :user AND purpose = :purpose AND used_at IS NULL ORDER BY id DESC LIMIT 1' . ($lock ? ' FOR UPDATE' : '')); $statement->execute(['user' => $userId, 'purpose' => $purpose]); return $statement->fetch() ?: null; }
    public function incrementAttempt(int $id): void { $statement = $this->pdo->prepare('UPDATE email_otps SET attempt_count = attempt_count + 1 WHERE id = :id'); $statement->execute(['id' => $id]); }
    public function markUsed(int $id): void { $statement = $this->pdo->prepare('UPDATE email_otps SET used_at = UTC_TIMESTAMP() WHERE id = :id AND used_at IS NULL'); $statement->execute(['id' => $id]); }
    public function lastCreatedAt(int $userId, string $purpose): ?string
    { $statement = $this->pdo->prepare('SELECT created_at FROM email_otps WHERE user_id = :user AND purpose = :purpose ORDER BY id DESC LIMIT 1'); $statement->execute(['user' => $userId, 'purpose' => $purpose]); $value = $statement->fetchColumn(); return $value === false ? null : (string) $value; }
}
