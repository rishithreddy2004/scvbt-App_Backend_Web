<?php
declare(strict_types=1);
namespace Scvbt\Logging;

final class Logger
{
    private string $file;
    public function __construct(string $file) { $this->file = $file; }
    public function error(string $event, array $context = []): void { $this->write('ERROR', $event, $context); }
    public function security(string $event, array $context = []): void { $this->write('SECURITY', $event, $context); }
    public function info(string $event, array $context = []): void { $this->write('INFO', $event, $context); }
    private function write(string $level, string $event, array $context): void
    {
        unset($context['password'], $context['otp'], $context['token'], $context['refreshToken'], $context['resetToken']);
        @file_put_contents($this->file, json_encode(['at' => gmdate('c'), 'level' => $level, 'event' => $event, 'context' => $context], JSON_UNESCAPED_SLASHES) . PHP_EOL, FILE_APPEND | LOCK_EX);
    }
}
