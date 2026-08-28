<?php
declare(strict_types=1);
namespace Scvbt\Security;

final class TokenGenerator
{
    public function opaque(int $bytes = 48): string { return rtrim(strtr(base64_encode(random_bytes($bytes)), '+/', '-_'), '='); }
    public function hash(string $token): string { return hash('sha256', $token); }
    public function otp(): string { return str_pad((string) random_int(0, 999999), 6, '0', STR_PAD_LEFT); }
}
