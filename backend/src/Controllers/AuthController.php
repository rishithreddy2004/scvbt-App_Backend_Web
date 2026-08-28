<?php
declare(strict_types=1);
namespace Scvbt\Controllers;

use Scvbt\Http\Request;
use Scvbt\Http\Response;
use Scvbt\Security\RateLimiter;
use Scvbt\Services\AuthService;
use Scvbt\Validators\AuthValidator;

final class AuthController
{
    private AuthService $auth; private AuthValidator $validator; private RateLimiter $limiter;
    public function __construct(AuthService $auth, AuthValidator $validator, RateLimiter $limiter) { $this->auth = $auth; $this->validator = $validator; $this->limiter = $limiter; }
    public function register(Request $request): void
    { $this->limiter->hit('register', $request->ip, 10, 3600); $data = $this->auth->register($this->validator->registration($request->body)); Response::success($data, 'Registration created. Verify your email to continue.', 201); }
    public function verifyEmail(Request $request): void
    { $data = $this->validator->emailOtp($request->body); $this->limiter->hit('verify_email', $request->ip . '|' . $data['email'], 10, 900); $this->auth->verifyEmail($data['email'], $data['otp']); Response::success(null, 'Email verified successfully.'); }
    public function resendOtp(Request $request): void
    { $email = $this->validator->emailOnly($request->body); $this->limiter->hit('resend_otp', $request->ip . '|' . $email, 5, 3600); $this->auth->resendOtp($email); Response::success(null, 'If verification is required, a new code has been sent.'); }
    public function login(Request $request): void
    { $data = $this->validator->credentials($request->body); $this->limiter->hit('login', $request->ip . '|' . $data['email'], 10, 900); Response::success($this->auth->login($data['email'], $data['password'], $data['role'] ?? null, $this->device($request)), 'Signed in successfully.'); }
    public function refresh(Request $request): void
    { $token = $this->validator->refreshToken($request->body); $this->limiter->hit('refresh', $request->ip, 60, 900); Response::success($this->auth->refresh($token, $this->device($request)), 'Session refreshed.'); }
    public function logout(Request $request): void
    { $token = $this->validator->refreshToken($request->body); $this->auth->logout((int) $request->attributes['user']['id'], $token); Response::success(null, 'Signed out successfully.'); }
    public function logoutAll(Request $request): void
    { $this->auth->logoutAll((int) $request->attributes['user']['id']); Response::success(null, 'All sessions have been signed out.'); }
    public function forgotPassword(Request $request): void
    { $email = $this->validator->emailOnly($request->body); $this->limiter->hit('forgot_password', $request->ip . '|' . $email, 5, 3600); $this->auth->forgotPassword($email); Response::success(null, 'If an account exists for this email, a reset code has been sent.'); }
    public function verifyResetOtp(Request $request): void
    { $data = $this->validator->emailOtp($request->body); $this->limiter->hit('verify_reset_otp', $request->ip . '|' . $data['email'], 10, 900); $token = $this->auth->verifyResetOtp($data['email'], $data['otp']); Response::success(['resetToken' => $token, 'expiresIn' => 900], 'Reset code verified.'); }
    public function resetPassword(Request $request): void
    { $data = $this->validator->resetPassword($request->body); $this->auth->resetPassword($data['resetToken'], $data['newPassword']); Response::success(null, 'Password reset successfully. Sign in again on all devices.'); }
    public function changePassword(Request $request): void
    { $data = $this->validator->changePassword($request->body); $refresh = isset($request->body['refreshToken']) ? $this->validator->refreshToken($request->body) : null; $this->auth->changePassword($request->attributes['user'], $data['currentPassword'], $data['newPassword'], $refresh); Response::success(null, 'Password changed successfully.'); }
    private function device(Request $request): ?string { $value = trim((string) ($request->input('deviceName') ?? $request->header('user-agent') ?? '')); return $value === '' ? null : mb_substr($value, 0, 180); }
}
