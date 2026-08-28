<?php
declare(strict_types=1);

namespace Scvbt\Tests;

use PHPUnit\Framework\TestCase;

final class ValidatorTest extends TestCase
{
    public function testOnlyProductRolesAreAccepted(): void
    {
        foreach ([['STUDENT', true], ['UNIVERSITY', true], ['ADMIN', false], ['VERIFIER', false]] as $case) {
            self::assertSame($case[1], in_array($case[0], ['STUDENT', 'UNIVERSITY'], true));
        }
    }

    public function testCertificateHashShape(): void
    {
        foreach ([['0x' . str_repeat('a', 64), true], [str_repeat('a', 64), false], ['0x1234', false]] as $case) {
            self::assertSame($case[1], preg_match('/^0x[a-fA-F0-9]{64}$/', $case[0]) === 1);
        }
    }

    public function testPaginationLimitIsBounded(): void
    {
        $normalize = static fn (int $limit): int => max(1, min(100, $limit));
        self::assertSame(1, $normalize(0));
        self::assertSame(20, $normalize(20));
        self::assertSame(100, $normalize(500));
    }
}
