<?php
declare(strict_types=1);
namespace Scvbt\Tests;

use PHPUnit\Framework\TestCase;
use Scvbt\Exceptions\ValidationException;
use Scvbt\Middleware\RoleMiddleware;
use Scvbt\Security\PasswordHasher;
use Scvbt\Security\TokenGenerator;
use Scvbt\Validators\AuthValidator;

final class AuthSecurityTest extends TestCase
{
    public function testRegistrationAllowsOnlyTwoRoles(): void
    {
        $validator = new AuthValidator();
        foreach (['ADMIN', 'VERIFIER', 'EMPLOYER'] as $role) {
            try { $validator->registration(['fullName' => 'Test User', 'email' => 'test@example.com', 'password' => 'long password', 'confirmPassword' => 'long password', 'role' => $role]); self::fail('Role should be rejected.'); }
            catch (ValidationException $exception) { self::assertArrayHasKey('role', $exception->errors); }
        }
        $student = $validator->registration(['fullName' => 'Test User', 'email' => 'TEST@example.com', 'password' => 'long password', 'confirmPassword' => 'long password', 'role' => 'student', 'rollNumber' => '20CS001', 'degree' => 'B.Tech Computer Science']);
        self::assertSame('STUDENT', $student['role']);
        self::assertSame('20CS001', $student['rollNumber']);
    }
    public function testStudentRegistrationRequiresProfileIdentifiers(): void
    {
        $this->expectException(ValidationException::class);
        (new AuthValidator())->registration(['fullName' => 'Test User', 'email' => 'test@example.com', 'password' => 'long password', 'confirmPassword' => 'long password', 'role' => 'STUDENT']);
    }
    public function testPasswordsAreOneWayAndVerifiable(): void
    { $hasher = new PasswordHasher(); $hash = $hasher->hash('correct horse battery staple'); self::assertNotSame('correct horse battery staple', $hash); self::assertTrue($hasher->verify('correct horse battery staple', $hash)); self::assertFalse($hasher->verify('wrong', $hash)); }
    public function testOpaqueTokensStoreAsStableHashes(): void
    { $generator = new TokenGenerator(); $token = $generator->opaque(); self::assertGreaterThanOrEqual(64, strlen($token)); self::assertSame(64, strlen($generator->hash($token))); self::assertNotSame($token, $generator->hash($token)); }
    public function testOtpIsAlwaysSixNumericDigits(): void
    { $generator = new TokenGenerator(); for ($i = 0; $i < 50; $i++) self::assertMatchesRegularExpression('/^\d{6}$/D', $generator->otp()); }
    public function testRoleMiddlewareRejectsUnsupportedRoles(): void
    { $this->expectException(\InvalidArgumentException::class); new RoleMiddleware('ADMIN'); }
    public function testPasswordIsNotSilentlyTrimmed(): void
    { $validator = new AuthValidator(); $data = $validator->registration(['fullName' => 'Test User', 'email' => 'test@example.com', 'password' => ' password ', 'confirmPassword' => ' password ', 'role' => 'UNIVERSITY']); self::assertSame(' password ', $data['password']); }
}
