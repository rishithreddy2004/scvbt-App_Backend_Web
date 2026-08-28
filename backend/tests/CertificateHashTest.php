<?php
declare(strict_types=1);
namespace Scvbt\Tests;

use PHPUnit\Framework\TestCase;
use Scvbt\Blockchain\CertificateHashService;

final class CertificateHashTest extends TestCase
{
    public function testEthereumKeccakVector(): void
    {
        $service = new CertificateHashService();
        self::assertSame('0x4e03657aea45a94fc7d47ba826c8d667c0d1e6e33a64a036ec44f58fa12d6c45', $service->hash('abc'));
    }

    public function testCanonicalizationIsStableAcrossWhitespaceAndCase(): void
    {
        $service = new CertificateHashService();
        $university = '550e8400-e29b-41d4-a716-446655440000';
        $first = ['studentName'=>' Arjun   Kumar ','rollNumber'=>'20CS001','degree'=>'B.Tech Computer Science','programme'=>'CSE','grade'=>'A+ / 9.4 CGPA','passingYear'=>2024];
        $second = ['studentName'=>'ARJUN KUMAR','rollNumber'=>' 20cs001 ','degree'=>'b.tech computer science','programme'=>'cse','grade'=>'a+ / 9.4 cgpa','passingYear'=>'2024'];
        self::assertSame($service->canonicalize($first,$university),$service->canonicalize($second,strtoupper($university)));
        self::assertSame($service->hash($service->canonicalize($first,$university)),$service->hash($service->canonicalize($second,$university)));
    }

    public function testCanonicalFieldOrderIsExplicit(): void
    {
        $service = new CertificateHashService();
        $data=['studentName'=>'A','rollNumber'=>'R','degree'=>'D','programme'=>'P','grade'=>'G','passingYear'=>2024];
        self::assertSame('scvbt:v1|a|r|d|p|g|2024|550e8400-e29b-41d4-a716-446655440000',$service->canonicalize($data,'550e8400-e29b-41d4-a716-446655440000'));
    }
}
