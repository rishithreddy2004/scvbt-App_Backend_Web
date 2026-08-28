<?php
declare(strict_types=1);
namespace Scvbt\Blockchain;

use Scvbt\Exceptions\ConflictException;

final class CertificateStateMachine
{
    private const ALLOWED = ['PENDING' => ['CONFIRMED', 'FAILED'], 'CONFIRMED' => ['REVOKED'], 'FAILED' => [], 'REVOKED' => []];

    public function assertTransition(string $from, string $to): void
    {
        if (!in_array($to, self::ALLOWED[$from] ?? [], true)) throw new ConflictException("Certificate cannot transition from {$from} to {$to}.");
    }

    public function canTransition(string $from, string $to): bool
    {
        return in_array($to, self::ALLOWED[$from] ?? [], true);
    }
}
