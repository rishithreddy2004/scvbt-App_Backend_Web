<?php
declare(strict_types=1);
namespace Scvbt\Services;

use Scvbt\Exceptions\ApiException;
use Scvbt\Exceptions\ValidationException;
use Scvbt\Repositories\OtpRepository;
use Scvbt\Security\TokenGenerator;

final class OtpService
{
    private OtpRepository $otps; private TokenGenerator $tokens;
    public function __construct(OtpRepository $otps, TokenGenerator $tokens) { $this->otps = $otps; $this->tokens = $tokens; }
    public function issue(int $userId, string $purpose, bool $enforceCooldown = false): string
    {
        $this->assertPurpose($purpose);
        if ($enforceCooldown) { $last = $this->otps->lastCreatedAt($userId, $purpose); if ($last !== null && strtotime($last . ' UTC') > time() - 60) throw new ApiException('Please wait before requesting another code.', 429); }
        $this->otps->invalidate($userId, $purpose); $otp = $this->tokens->otp(); $this->otps->create($userId, password_hash($otp, PASSWORD_DEFAULT), $purpose, 600); return $otp;
    }
    public function verify(int $userId, string $purpose, string $otp): void
    {
        $this->assertPurpose($purpose); $record = $this->otps->latestActive($userId, $purpose, true);
        if ($record === null || strtotime($record['expires_at'] . ' UTC') <= time()) throw new ValidationException(['otp' => 'The code is invalid or has expired.']);
        if ((int) $record['attempt_count'] >= 5) throw new ApiException('Too many incorrect code attempts.', 429);
        if (!password_verify($otp, $record['otp_hash'])) { $this->otps->incrementAttempt((int) $record['id']); throw new ValidationException(['otp' => 'The code is invalid or has expired.']); }
        $this->otps->markUsed((int) $record['id']);
    }
    public function invalidate(int $userId, string $purpose): void { $this->otps->invalidate($userId, $purpose); }
    private function assertPurpose(string $purpose): void { if (!in_array($purpose, ['EMAIL_VERIFICATION', 'PASSWORD_RESET'], true)) throw new \InvalidArgumentException('Unsupported OTP purpose.'); }
}
