<?php
declare(strict_types=1);
namespace Scvbt\Mail;

use PHPMailer\PHPMailer\PHPMailer;
use Scvbt\Config\Env;
use Scvbt\Exceptions\ServiceUnavailableException;
use Scvbt\Logging\Logger;

final class PhpMailerService implements MailServiceInterface
{
    private Logger $logger;
    public function __construct(Logger $logger) { $this->logger=$logger; }
    public function sendVerificationOtp(string $email, string $name, string $otp, int $expiresMinutes): void
    { $this->sendOtp($email, $name, $otp, $expiresMinutes, 'Your SCVBT verification code', 'Verify your email address'); }
    public function sendPasswordResetOtp(string $email, string $name, string $otp, int $expiresMinutes): void
    { $this->sendOtp($email, $name, $otp, $expiresMinutes, 'Reset your SCVBT password', 'Reset your password'); }
    public function sendCertificateIssuedNotification(string $email, string $name, array $certificate): void
    { $this->send($email, $name, 'Your SCVBT certificate is available', '<p>Hello ' . $this->e($name) . ',</p><p>Your credential is now available in SCVBT.</p>'); }
    private function sendOtp(string $email, string $name, string $otp, int $minutes, string $subject, string $heading): void
    {
        $body = '<h2>' . $this->e($heading) . '</h2><p>Hello ' . $this->e($name) . ',</p><p>Your SCVBT code is:</p><p style="font-size:28px;font-weight:bold;letter-spacing:6px">' . $this->e($otp) . '</p><p>It expires in ' . $minutes . ' minutes. Do not share this code. If you did not request it, ignore this email.</p>';
        $this->send($email, $name, $subject, $body);
    }
    private function send(string $email, string $name, string $subject, string $html): void
    {
        try {
            $mail = new PHPMailer(true); $mail->isSMTP(); $mail->Host = Env::string('MAIL_HOST'); $mail->Port = Env::int('MAIL_PORT', 587);
            $mail->SMTPAuth = true; $mail->Username = Env::string('MAIL_USERNAME'); $mail->Password = Env::string('MAIL_PASSWORD');
            $encryption = strtolower(Env::string('MAIL_ENCRYPTION', 'tls')); if ($encryption !== 'none') $mail->SMTPSecure = $encryption;
            $mail->CharSet = 'UTF-8'; $mail->setFrom(Env::string('MAIL_FROM_ADDRESS'), Env::string('MAIL_FROM_NAME', 'SCVBT'));
            $mail->addAddress($email, $name); $mail->isHTML(true); $mail->Subject = $subject; $mail->Body = $html; $mail->AltBody = trim(strip_tags(str_replace(['</p>', '<br>'], ["\n", "\n"], $html))); $mail->send();
        } catch (\Throwable $exception) { $this->logger->error('mail_delivery_failed',['recipientHash'=>hash('sha256',strtolower($email)),'type'=>$exception::class]);throw new ServiceUnavailableException('Email could not be sent. Please try again.'); }
    }
    private function e(string $value): string { return htmlspecialchars($value, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8'); }
}
