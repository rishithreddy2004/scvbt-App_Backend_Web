<?php
declare(strict_types=1);
namespace Scvbt\Security;

use Firebase\JWT\JWT;
use Firebase\JWT\Key;
use Scvbt\Config\Env;
use Scvbt\Exceptions\AuthenticationException;

final class JwtService
{
    private string $secret; private int $ttl;
    public function __construct() { $this->secret = Env::string('JWT_SECRET'); $this->ttl = Env::int('JWT_ACCESS_TTL', 900); if (strlen($this->secret) < 32) throw new \RuntimeException('JWT_SECRET must contain at least 32 characters.'); }
    public function issue(array $user): array
    {
        $now = time(); $payload = ['sub' => $user['uuid'], 'role' => $user['role'], 'iat' => $now, 'exp' => $now + $this->ttl, 'jti' => bin2hex(random_bytes(16))];
        return ['token' => JWT::encode($payload, $this->secret, 'HS256'), 'expiresIn' => $this->ttl];
    }
    public function decode(string $token): array
    { try { return (array) JWT::decode($token, new Key($this->secret, 'HS256')); } catch (\Throwable) { throw new AuthenticationException('Invalid or expired access token.'); } }
}
