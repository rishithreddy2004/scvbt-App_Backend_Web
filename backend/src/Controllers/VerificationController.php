<?php
declare(strict_types=1);
namespace Scvbt\Controllers;

use Scvbt\Http\Request;
use Scvbt\Http\Response;
use Scvbt\Services\VerificationService;

final class VerificationController
{
    private VerificationService $service;
    public function __construct(VerificationService $service){$this->service=$service;}
    public function hash(Request $r): void { Response::success($this->service->hash((string)$r->attributes['certificateHash'],$r->ip,$this->optionalUser($r)),'Certificate verification completed.'); }
    public function certificate(Request $r): void { Response::success($this->service->qr((string)$r->attributes['uuid'],$r->ip,$this->optionalUser($r)),'Certificate verification completed.'); }
    public function rollNumber(Request $r): void { Response::success($this->service->roll((string)($r->query['rollNumber']??$r->query['roll']??''),isset($r->query['universityId'])?(string)$r->query['universityId']:null,$r->query,$r->ip,$this->optionalUser($r)),'Certificate search completed.'); }
    private function optionalUser(Request $r): ?int { $id=$r->attributes['userId']??($r->attributes['user']['id']??null);return is_numeric($id)?(int)$id:null; }
}
