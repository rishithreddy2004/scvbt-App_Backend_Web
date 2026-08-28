<?php
declare(strict_types=1);
namespace Scvbt\Tests;

use PHPUnit\Framework\TestCase;
use Scvbt\Blockchain\CertificateStateMachine;
use Scvbt\Exceptions\ConflictException;

final class CertificateStateTest extends TestCase
{
    public function testAllowedTransitions(): void
    {
        $states=new CertificateStateMachine();
        self::assertTrue($states->canTransition('PENDING','CONFIRMED'));
        self::assertTrue($states->canTransition('PENDING','FAILED'));
        self::assertTrue($states->canTransition('CONFIRMED','REVOKED'));
    }

    public function testTerminalAndReverseTransitionsAreRejected(): void
    {
        $states=new CertificateStateMachine();
        foreach([['REVOKED','CONFIRMED'],['FAILED','REVOKED'],['CONFIRMED','PENDING'],['PENDING','REVOKED']] as $transition)self::assertFalse($states->canTransition($transition[0],$transition[1]));
        $this->expectException(ConflictException::class);
        $states->assertTransition('REVOKED','CONFIRMED');
    }
}
