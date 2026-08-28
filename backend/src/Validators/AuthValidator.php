<?php
declare(strict_types=1);
namespace Scvbt\Validators;

use Scvbt\Exceptions\ValidationException;

final class AuthValidator
{
    public function registration(array $input): array
    {
        $errors = [];
        $name = trim((string) ($input['fullName'] ?? ''));
        $email = $this->email($input['email'] ?? null, $errors);
        $role = strtoupper(trim((string) ($input['role'] ?? '')));
        $password = (string) ($input['password'] ?? '');
        if (!in_array($role, ['STUDENT', 'UNIVERSITY'], true)) $errors['role'] = 'Choose Student or University.';
        $rollNumber = trim((string) ($input['rollNumber'] ?? ''));
        $degree = trim((string) ($input['degree'] ?? ''));
        $institutionName = trim((string) ($input['institutionName'] ?? $name));
        $institutionCode = trim((string) ($input['institutionCode'] ?? ''));
        $location = trim((string) ($input['location'] ?? ''));
        if ($role === 'STUDENT') {
            if ($name === '' || mb_strlen($name) > 120) $errors['fullName'] = 'Enter your full name.';
            if ($rollNumber === '' || mb_strlen($rollNumber) > 64) $errors['rollNumber'] = 'Enter your roll number.';
            if ($degree === '' || mb_strlen($degree) > 180) $errors['degree'] = 'Enter your degree or programme.';
        } elseif ($role === 'UNIVERSITY') {
            if ($institutionName === '' || mb_strlen($institutionName) > 120) $errors['institutionName'] = 'Enter institution name of up to 120 characters.';
            if ($institutionCode !== '' && mb_strlen($institutionCode) > 64) $errors['institutionCode'] = 'Institution code must not exceed 64 characters.';
            if ($location !== '' && mb_strlen($location) > 180) $errors['location'] = 'Location must not exceed 180 characters.';
            $name = $institutionName;
        } else {
            if ($name === '' || mb_strlen($name) > 120) $errors['fullName'] = 'Enter a name of up to 120 characters.';
        }
        $this->password($password, $errors, 'password');
        if ($password !== (string) ($input['confirmPassword'] ?? '')) $errors['confirmPassword'] = 'Passwords do not match.';
        $this->throwIfAny($errors);
        return ['fullName' => $name, 'email' => $email, 'password' => $password, 'role' => $role, 'rollNumber' => $role === 'STUDENT' ? $rollNumber : null, 'degree' => $role === 'STUDENT' ? $degree : null, 'institutionName' => $role === 'UNIVERSITY' ? $institutionName : null, 'institutionCode' => $role === 'UNIVERSITY' && $institutionCode !== '' ? $institutionCode : null, 'location' => $role === 'UNIVERSITY' && $location !== '' ? $location : null];
    }

    public function credentials(array $input): array
    {
        $errors = []; $email = $this->email($input['email'] ?? null, $errors);
        $password = (string) ($input['password'] ?? '');
        $role = isset($input['role']) ? strtoupper(trim((string) $input['role'])) : null;
        if ($password === '') $errors['password'] = 'Enter your password.';
        $this->throwIfAny($errors); return ['email' => $email, 'password' => $password, 'role' => $role];
    }

    public function emailOtp(array $input): array
    {
        $errors = []; $email = $this->email($input['email'] ?? null, $errors); $otp = (string) ($input['otp'] ?? '');
        if (!preg_match('/^\d{6}$/D', $otp)) $errors['otp'] = 'Enter the six-digit code.';
        $this->throwIfAny($errors); return ['email' => $email, 'otp' => $otp];
    }

    public function emailOnly(array $input): string
    { $errors = []; $email = $this->email($input['email'] ?? null, $errors); $this->throwIfAny($errors); return $email; }

    public function refreshToken(array $input): string
    { $token = (string) ($input['refreshToken'] ?? ''); if (strlen($token) < 32) throw new ValidationException(['refreshToken' => 'A valid refresh token is required.']); return $token; }

    public function resetPassword(array $input): array
    {
        $errors = []; $token = (string) ($input['resetToken'] ?? ''); $password = (string) ($input['newPassword'] ?? '');
        if (strlen($token) < 32) $errors['resetToken'] = 'A valid reset token is required.';
        $this->password($password, $errors, 'newPassword');
        if ($password !== (string) ($input['confirmPassword'] ?? '')) $errors['confirmPassword'] = 'Passwords do not match.';
        $this->throwIfAny($errors); return ['resetToken' => $token, 'newPassword' => $password];
    }

    public function changePassword(array $input): array
    {
        $errors = []; $current = (string) ($input['currentPassword'] ?? ''); $new = (string) ($input['newPassword'] ?? '');
        if ($current === '') $errors['currentPassword'] = 'Enter your current password.';
        $this->password($new, $errors, 'newPassword');
        if ($new !== (string) ($input['confirmPassword'] ?? '')) $errors['confirmPassword'] = 'Passwords do not match.';
        $this->throwIfAny($errors); return ['currentPassword' => $current, 'newPassword' => $new];
    }

    private function email(mixed $value, array &$errors): string
    { $email = strtolower(trim((string) $value)); if (!filter_var($email, FILTER_VALIDATE_EMAIL) || strlen($email) > 254) $errors['email'] = 'Enter a valid email address.'; return $email; }
    private function password(string $value, array &$errors, string $field): void
    { $length = strlen($value); if ($length < 8 || $length > 128) $errors[$field] = 'Use a password between 8 and 128 characters.'; }
    private function throwIfAny(array $errors): void { if ($errors !== []) throw new ValidationException($errors); }
}
