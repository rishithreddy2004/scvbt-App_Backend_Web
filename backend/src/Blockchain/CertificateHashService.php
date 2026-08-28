<?php
declare(strict_types=1);
namespace Scvbt\Blockchain;

use kornrunner\Keccak;

final class CertificateHashService
{
    public function canonicalize(array $data, string $universityUuid): string
    {
        $normalize = static fn(mixed $value): string => mb_strtolower(trim(preg_replace('/\s+/u', ' ', (string) $value) ?? (string) $value), 'UTF-8');
        return implode('|', [
            'scvbt:v1', $normalize($data['studentName'] ?? ''), $normalize($data['rollNumber'] ?? ''),
            $normalize($data['degree'] ?? ''), $normalize($data['programme'] ?? ''), $normalize($data['grade'] ?? ''),
            (string) ((int) ($data['passingYear'] ?? 0)), strtolower($universityUuid),
        ]);
    }

    public function hash(string $canonical): string
    {
        return '0x' . Keccak::hash($canonical, 256);
    }
}
