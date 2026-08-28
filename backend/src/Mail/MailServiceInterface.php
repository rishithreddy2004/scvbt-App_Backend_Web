<?php
declare(strict_types=1);
namespace Scvbt\Mail;

interface MailServiceInterface
{
    public function sendVerificationOtp(string $email, string $name, string $otp, int $expiresMinutes): void;
    public function sendPasswordResetOtp(string $email, string $name, string $otp, int $expiresMinutes): void;
    public function sendCertificateIssuedNotification(string $email, string $name, array $certificate): void;
}
