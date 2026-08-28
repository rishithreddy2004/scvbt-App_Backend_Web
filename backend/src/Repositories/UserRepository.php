<?php
declare(strict_types=1);
namespace Scvbt\Repositories;

use PDO;
use Scvbt\Config\Database;

final class UserRepository
{
    private PDO $pdo;
    public function __construct(Database $database) { $this->pdo = $database->pdo(); }
    public function findByEmail(string $email, bool $lock = false): ?array
    { $statement = $this->pdo->prepare('SELECT * FROM users WHERE email = :email' . ($lock ? ' FOR UPDATE' : '')); $statement->execute(['email' => $email]); return $statement->fetch() ?: null; }
    public function findByUuid(string $uuid): ?array
    { $statement = $this->pdo->prepare('SELECT * FROM users WHERE uuid = :uuid'); $statement->execute(['uuid' => $uuid]); return $statement->fetch() ?: null; }
    public function create(string $uuid, string $name, string $email, string $passwordHash, string $role, array $profileData = []): array
    {
        $statement = $this->pdo->prepare('INSERT INTO users (uuid, full_name, email, password_hash, role) VALUES (:uuid, :name, :email, :password, :role)');
        $statement->execute(['uuid' => $uuid, 'name' => $name, 'email' => $email, 'password' => $passwordHash, 'role' => $role]);
        $id = (int) $this->pdo->lastInsertId();
        if ($role === 'STUDENT') { $profile = $this->pdo->prepare('INSERT INTO student_profiles (user_id, roll_number, degree) VALUES (:id, :roll, :degree)'); $profile->bindValue(':roll', $profileData['rollNumber'] ?? null); $profile->bindValue(':degree', $profileData['degree'] ?? null); }
        else { $profile = $this->pdo->prepare('INSERT INTO university_profiles (user_id, name, institution_code, location, contact_email, wallet_address, blockchain_authorized) VALUES (:id, :name, :code, :location, :email, \'0xf39fd6e51aad88f6f4ce6ab8827279cfffb92266\', 1)'); $profile->bindValue(':name', $profileData['institutionName'] ?? $name); $profile->bindValue(':code', $profileData['institutionCode'] ?? null); $profile->bindValue(':location', $profileData['location'] ?? null); $profile->bindValue(':email', $email); }
        $profile->bindValue(':id', $id, PDO::PARAM_INT); $profile->execute();
        return ['id' => $id, 'uuid' => $uuid, 'full_name' => $name, 'email' => $email, 'role' => $role, 'account_status' => 'ACTIVE', 'email_verified_at' => null, 'password_hash' => $passwordHash];
    }
    public function markEmailVerified(int $id): void { $this->execute('UPDATE users SET email_verified_at = UTC_TIMESTAMP() WHERE id = :id AND email_verified_at IS NULL', ['id' => $id]); }
    public function recordLogin(int $id): void { $this->execute('UPDATE users SET last_login_at = UTC_TIMESTAMP() WHERE id = :id', ['id' => $id]); }
    public function updatePassword(int $id, string $hash): void { $this->execute('UPDATE users SET password_hash = :hash WHERE id = :id', ['hash' => $hash, 'id' => $id]); }
    private function execute(string $sql, array $parameters): void { $statement = $this->pdo->prepare($sql); $statement->execute($parameters); }
}
