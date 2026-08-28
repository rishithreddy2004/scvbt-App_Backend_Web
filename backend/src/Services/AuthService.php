<?php
declare(strict_types=1);
namespace Scvbt\Services;

use PDO;
use Ramsey\Uuid\Uuid;
use Scvbt\Config\Database;
use Scvbt\Config\Env;
use Scvbt\Exceptions\AuthenticationException;
use Scvbt\Exceptions\ConflictException;
use Scvbt\Exceptions\ValidationException;
use Scvbt\Mail\MailServiceInterface;
use Scvbt\Repositories\OtpRepository;
use Scvbt\Repositories\TokenRepository;
use Scvbt\Repositories\UserRepository;
use Scvbt\Security\JwtService;
use Scvbt\Security\PasswordHasher;
use Scvbt\Security\TokenGenerator;

final class AuthService
{
    private PDO $pdo; private UserRepository $users; private TokenRepository $tokens; private OtpRepository $otpRepository; private OtpService $otps; private MailServiceInterface $mail; private PasswordHasher $passwords; private TokenGenerator $generator; private JwtService $jwt; private WalletService $wallets;
    public function __construct(Database $database, UserRepository $users, TokenRepository $tokens, OtpRepository $otpRepository, OtpService $otps, MailServiceInterface $mail, PasswordHasher $passwords, TokenGenerator $generator, JwtService $jwt, WalletService $wallets)
    { $this->pdo = $database->pdo(); $this->users = $users; $this->tokens = $tokens; $this->otpRepository = $otpRepository; $this->otps = $otps; $this->mail = $mail; $this->passwords = $passwords; $this->generator = $generator; $this->jwt = $jwt; $this->wallets = $wallets; }
    public function register(array $data): array
    {
        if ($this->users->findByEmail($data['email']) !== null) throw new ConflictException('An account with this email already exists.');
        $this->pdo->beginTransaction();
        try { $user = $this->users->create(Uuid::uuid4()->toString(), $data['fullName'], $data['email'], $this->passwords->hash($data['password']), $data['role'], ['rollNumber' => $data['rollNumber'] ?? null, 'degree' => $data['degree'] ?? null, 'institutionName' => $data['institutionName'] ?? null, 'institutionCode' => $data['institutionCode'] ?? null, 'location' => $data['location'] ?? null]); $otp = $this->otps->issue((int) $user['id'], 'EMAIL_VERIFICATION'); $this->wallets->generate((int) $user['id'], $data['role']); $this->pdo->commit(); }
        catch (\PDOException $exception) { if ($this->pdo->inTransaction()) $this->pdo->rollBack(); if ((string) $exception->getCode() === '23000') throw new ConflictException('An account with this email already exists.'); throw $exception; }
        catch (\Throwable $exception) { if ($this->pdo->inTransaction()) $this->pdo->rollBack(); throw $exception; }
        $this->mail->sendVerificationOtp($user['email'], $user['full_name'], $otp, 10);
        return ['verificationRequired' => true, 'email' => $user['email']];
    }
    public function verifyEmail(string $email, string $otp): void
    { $this->pdo->beginTransaction(); try { $user = $this->users->findByEmail($email, true); if ($user === null) throw new ValidationException(['otp' => 'The code is invalid or has expired.']); $this->otps->verify((int) $user['id'], 'EMAIL_VERIFICATION', $otp); $this->users->markEmailVerified((int) $user['id']); $this->pdo->commit(); } catch (ValidationException $e) { if ($this->pdo->inTransaction()) $this->pdo->commit(); throw $e; } catch (\Throwable $e) { if ($this->pdo->inTransaction()) $this->pdo->rollBack(); throw $e; } }
    public function resendOtp(string $email): void
    { $user = $this->users->findByEmail($email); if ($user === null || $user['email_verified_at'] !== null) return; $otp = $this->otps->issue((int) $user['id'], 'EMAIL_VERIFICATION', true); $this->mail->sendVerificationOtp($user['email'], $user['full_name'], $otp, 10); }
    public function login(string $email, string $password, ?string $expectedRole = null, ?string $device = null): array
    {
        $user = $this->users->findByEmail($email); 
        if ($user === null) throw new AuthenticationException('Account does not exist.');
        if (!$this->passwords->verify($password, $user['password_hash'])) throw new AuthenticationException('Invalid password.');
        
        if ($expectedRole !== null && strtoupper((string) $user['role']) !== strtoupper($expectedRole)) {
            $roleLabel = strtoupper((string) $user['role']) === 'STUDENT' ? 'Student' : 'University';
            throw new AuthenticationException("This account is registered as a {$roleLabel}. Please select the {$roleLabel} tab to sign in.");
        }

        if ($user['account_status'] !== 'ACTIVE') throw new AuthenticationException('This account is not active.');
        if ($user['email_verified_at'] === null) throw new AuthenticationException('Verify your email before signing in.');
        if ($this->passwords->needsRehash($user['password_hash'])) $this->users->updatePassword((int) $user['id'], $this->passwords->hash($password));
        $this->users->recordLogin((int) $user['id']); return $this->session($user, $device);
    }
    public function refresh(string $rawToken, ?string $device = null): array
    {
        $hash = $this->generator->hash($rawToken); $this->pdo->beginTransaction();
        try { $user = $this->tokens->findActiveRefresh($hash, true); if ($user === null || $user['account_status'] !== 'ACTIVE' || $user['email_verified_at'] === null) throw new AuthenticationException('Invalid or expired refresh token.'); $this->tokens->revokeRefresh($hash); $result = $this->session($user, $device); $this->pdo->commit(); return $result; }
        catch (\Throwable $e) { if ($this->pdo->inTransaction()) $this->pdo->rollBack(); throw $e; }
    }
    public function logout(int $userId, string $rawToken): void { $this->tokens->revokeRefresh($this->generator->hash($rawToken), $userId); }
    public function logoutAll(int $userId): void { $this->tokens->revokeAll($userId); }
    public function forgotPassword(string $email): void
    { $user = $this->users->findByEmail($email); if ($user === null || $user['account_status'] !== 'ACTIVE') return; $otp = $this->otps->issue((int) $user['id'], 'PASSWORD_RESET', true); try { $this->mail->sendPasswordResetOtp($user['email'], $user['full_name'], $otp, 10); } catch (\Throwable $ignored) {} }
    public function verifyResetOtp(string $email, string $otp): string
    {
        $this->pdo->beginTransaction(); try { $user = $this->users->findByEmail($email, true); if ($user === null) throw new ValidationException(['otp' => 'The code is invalid or has expired.']); $this->otps->verify((int) $user['id'], 'PASSWORD_RESET', $otp); $this->tokens->invalidateResetTokens((int) $user['id']); $raw = $this->generator->opaque(); $this->tokens->createResetToken((int) $user['id'], $this->generator->hash($raw), 900); $this->pdo->commit(); return $raw; } catch (ValidationException $e) { if ($this->pdo->inTransaction()) $this->pdo->commit(); throw $e; } catch (\Throwable $e) { if ($this->pdo->inTransaction()) $this->pdo->rollBack(); throw $e; }
    }
    public function resetPassword(string $rawToken, string $newPassword): void
    {
        $this->pdo->beginTransaction(); try { $token = $this->tokens->findActiveReset($this->generator->hash($rawToken), true); if ($token === null) throw new ValidationException(['resetToken' => 'The reset token is invalid or has expired.']); $userId = (int) $token['user_id']; $this->users->updatePassword($userId, $this->passwords->hash($newPassword)); $this->tokens->useResetToken((int) $token['id']); $this->tokens->invalidateResetTokens($userId); $this->otps->invalidate($userId, 'PASSWORD_RESET'); $this->tokens->revokeAll($userId); $this->pdo->commit(); } catch (\Throwable $e) { if ($this->pdo->inTransaction()) $this->pdo->rollBack(); throw $e; }
    }
    public function changePassword(array $user, string $current, string $new, ?string $currentRefresh = null): void
    { if (!$this->passwords->verify($current, $user['password_hash'])) throw new ValidationException(['currentPassword' => 'The current password is incorrect.']); $this->pdo->beginTransaction(); try { $this->users->updatePassword((int) $user['id'], $this->passwords->hash($new)); $this->tokens->revokeAll((int) $user['id'], $currentRefresh === null ? null : $this->generator->hash($currentRefresh)); $this->pdo->commit(); } catch (\Throwable $e) { if ($this->pdo->inTransaction()) $this->pdo->rollBack(); throw $e; } }
    private function session(array $user, ?string $device): array
    { $access = $this->jwt->issue($user); $raw = $this->generator->opaque(); $this->tokens->createRefresh((int) $user['id'], $this->generator->hash($raw), Env::int('REFRESH_TOKEN_TTL_DAYS', 30), $device); return ['accessToken' => $access['token'], 'refreshToken' => $raw, 'expiresIn' => $access['expiresIn'], 'user' => $this->publicUser($user)]; }
    private function publicUser(array $user): array { return ['id' => $user['uuid'], 'fullName' => $user['full_name'], 'email' => $user['email'], 'role' => $user['role']]; }
}
