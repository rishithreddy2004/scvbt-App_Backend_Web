<?php
declare(strict_types=1);
namespace Scvbt\Services;

use Dompdf\Dompdf;

final class CertificatePdfService
{
    public function render(array $certificate): string
    {
        $e=static fn($v): string=>htmlspecialchars((string)$v,ENT_QUOTES|ENT_SUBSTITUTE,'UTF-8');
        $html='<!doctype html><html><head><meta charset="utf-8"><style>body{font-family:DejaVu Sans,sans-serif;color:#142038;padding:44px}h1{color:#1769ff}.box{border:1px solid #91a0b8;padding:20px;margin-top:24px}.hash{font-family:monospace;word-break:break-all;font-size:11px}</style></head><body><h1>SCVBT Certificate Record</h1><h2>'.$e($certificate['degree']).'</h2><p>Issued to <strong>'.$e($certificate['studentName']).'</strong></p><div class="box"><p>University: '.$e($certificate['university']['name']??'').'</p><p>Roll number: '.$e($certificate['rollNumber']).'</p><p>Grade: '.$e($certificate['grade']).'</p><p>Passing year: '.$e($certificate['passingYear']).'</p><p>Status: '.$e($certificate['status']).'</p><p class="hash">Certificate hash: '.$e($certificate['certificateHash']).'</p><p class="hash">QR verification reference: scvbt://verify/'.$e($certificate['id']).'</p></div><p>Verify using SCVBT. This record does not represent a handwritten university signature.</p></body></html>';
        $pdf=new Dompdf();$pdf->loadHtml($html);$pdf->setPaper('A4');$pdf->render();return $pdf->output();
    }
}
