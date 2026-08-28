<?php
declare(strict_types=1);
namespace Scvbt\Repositories;

use PDO;
use Scvbt\Config\Database;

final class TokenRepository
{
    private PDO $pdo;
    public function __construct(Database $database) { $this->pdo = $database->pdo(); }
    public function createRefresh(int $userId, string $hash, int $ttlDays, ?string $device): void
    { $statement = $this->pdo->prepare('INSERT INTO refresh_tokens (user_id, token_hash, expires_at, device_name) VALUES (:user, :hash, DATE_ADD(UTC_TIMESTAMP(), INTERVAL :days DAY), :device)'); $statement->bindValue(':user', $userId, PDO::PARAM_INT); $statement->bindValue(':hash', $hash); $statement->bindValue(':days', $ttlDays, PDO::PARAM_INT); $statement->bindValue(':device', $device); $statement->execute(); }
    public function findActiveRefresh(string $hash, bool $lock = false): ?array
    { $statement = $this->pdo->prepare('SELECT rt.*, u.id, u.uuid, u.full_name, u.email, u.role, u.account_status, u.email_verified_at FROM refresh_tokens rt JOIN users u ON u.id = rt.user_id WHERE rt.token_hash = :hash AND rt.revoked_at IS NULL AND rt.expires_at > UTC_TIMESTAMP()' . ($lock ? ' FOR UPDATE' : '')); $statement->execute(['hash' => $hash]); return $statement->fetch() ?: null; }
    public function revokeRefresh(string $hash, ?int $userId = null): bool
    { $sql = 'UPDATE refresh_tokens SET revoked_at = UTC_TIMESTAMP(), last_used_at = UTC_TIMESTAMP() WHERE token_hash = :hash AND revoked_at IS NULL' . ($userId === null ? '' : ' AND user_id = :user'); $params = ['hash' => $hash]; if ($userId !== null) $params['user'] = $userId; $statement = $this->pdo->prepare($sql); $statement->execute($params); return $statement->rowCount() > 0; }
    public function revokeAll(int $userId, ?string $exceptHash = null): void
    { $sql = 'UPDATE refresh_tokens SET revoked_at = UTC_TIMESTAMP() WHERE user_id = :user AND revoked_at IS NULL'; $params = ['user' => $userId]; if ($exceptHash !== null) { $sql .= ' AND token_hash <> :except'; $params['except'] = $exceptHash; } $statement = $this->pdo->prepare($sql); $statement->execute($params); }
    public function invalidateResetTokens(int $userId): void { $statement = $this->pdo->prepare('UPDATE password_reset_tokens SET used_at = UTC_TIMESTAMP() WHERE user_id = :user AND used_at IS NULL'); $statement->execute(['user' => $userId]); }
    public function createResetToken(int $userId, string $hash, int $ttlSeconds): void
    { $statement = $this->pdo->prepare('INSERT INTO password_reset_tokens (user_id, token_hash, expires_at) VALUES (:user, :hash, DATE_ADD(UTC_TIMESTAMP(), INTERVAL :ttl SECOND))'); $statement->bindValue(':user', $userId, PDO::PARAM_INT); $statement->bindValue(':hash', $hash); $statement->bindValue(':ttl', $ttlSeconds, PDO::PARAM_INT); $statement->execute(); }
    public function findActiveReset(string $hash, bool $lock = false): ?array
    { $statement = $this->pdo->prepare('SELECT * FROM password_reset_tokens WHERE token_hash = :hash AND used_at IS NULL AND expires_at > UTC_TIMESTAMP()' . ($lock ? ' FOR UPDATE' : '')); $statement->execute(['hash' => $hash]); return $statement->fetch() ?: null; }
    public function useResetToken(int $id): void { $statement = $this->pdo->prepare('UPDATE password_reset_tokens SET used_at = UTC_TIMESTAMP() WHERE id = :id AND used_at IS NULL'); $statement->execute(['id' => $id]); }
}
