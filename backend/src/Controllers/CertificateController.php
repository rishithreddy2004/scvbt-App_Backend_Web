<?php
declare(strict_types=1);
namespace Scvbt\Controllers;

use Scvbt\Exceptions\AuthenticationException;
use Scvbt\Http\Request;
use Scvbt\Http\Response;
use Scvbt\Services\CertificateService;
use Scvbt\Services\CertificatePdfService;

final class CertificateController
{
    private CertificateService $service;
    private CertificatePdfService $pdf;
    public function __construct(CertificateService $service,CertificatePdfService $pdf){$this->service=$service;$this->pdf=$pdf;}
    public function studentIndex(Request $r): void { Response::success($this->service->studentList($this->userId($r),$r->query),'Certificates retrieved.'); }
    public function studentShow(Request $r): void { Response::success($this->service->studentDetail($this->userId($r),(string)$r->attributes['uuid']),'Certificate retrieved.'); }
    public function show(Request $r): void { Response::success($this->service->detailForUser($this->userId($r),$this->role($r),(string)$r->attributes['uuid']),'Certificate retrieved.'); }
    public function timeline(Request $r): void { Response::success(['items'=>$this->service->timeline($this->userId($r),$this->role($r),(string)$r->attributes['uuid'])],'Certificate timeline retrieved.'); }
    public function share(Request $r): void { Response::success($this->service->share($this->userId($r),$this->role($r),(string)$r->attributes['uuid'], $r->header('host')),'Share metadata retrieved.'); }
    public function downloadJson(Request $r): void { Response::download($this->service->jsonDownload($this->userId($r),$this->role($r),(string)$r->attributes['uuid']),'application/json','scvbt-certificate-'.$r->attributes['uuid'].'.json'); }
    public function downloadPdf(Request $r): void { $data=$this->service->detailForUser($this->userId($r),$this->role($r),(string)$r->attributes['uuid']);Response::download($this->pdf->render($data),'application/pdf','scvbt-certificate-'.$r->attributes['uuid'].'.pdf'); }
    public function transactionStatus(Request $r): void { Response::success($this->service->transactionStatus($this->userId($r),$this->role($r),(string)($r->attributes['id']??$r->attributes['uuid'])),'Transaction status retrieved.'); }
    private function userId(Request $r): int { $id=$r->attributes['userId']??($r->attributes['user']['id']??null);if(!is_numeric($id))throw new AuthenticationException();return (int)$id; }
    private function role(Request $r): string { $role=(string)($r->attributes['role']??($r->attributes['user']['role']??''));if(!in_array($role,['STUDENT','UNIVERSITY'],true))throw new AuthenticationException();return $role; }
}
