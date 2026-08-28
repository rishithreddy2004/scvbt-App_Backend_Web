<?php
declare(strict_types=1);
namespace Scvbt\Controllers;

use Scvbt\Exceptions\AuthenticationException;
use Scvbt\Http\Request;
use Scvbt\Http\Response;
use Scvbt\Services\BulkCertificateService;
use Scvbt\Services\CertificateService;

final class UniversityController
{
    private CertificateService $certificates;private BulkCertificateService $bulk;
    public function __construct(CertificateService $certificates,BulkCertificateService $bulk){$this->certificates=$certificates;$this->bulk=$bulk;}
    public function dashboard(Request $r): void { Response::success($this->certificates->dashboard($this->userId($r)),'University dashboard retrieved.'); }
    public function lookupStudent(Request $r): void { Response::success($this->certificates->lookupStudent((string)($r->query['rollNumber']??'')),'Student lookup completed.'); }
    public function issue(Request $r): void { Response::success($this->certificates->issue($this->userId($r),$r->body,$r->header('idempotency-key')),'Certificate prepared for blockchain signing.',201); }
    public function record(Request $r): void { Response::success($this->certificates->recordTransaction($this->userId($r),(string)($r->attributes['certificateId']??$r->attributes['uuid'])),'Certificate recorded on blockchain.'); }
    public function transaction(Request $r): void { Response::success($this->certificates->submitTransaction($this->userId($r),(string)($r->attributes['certificateId']??$r->attributes['uuid']),(string)$r->input('transactionHash')),'Certificate transaction confirmed.'); }
    public function revoke(Request $r): void { Response::success($this->certificates->prepareRevocation($this->userId($r),(string)($r->attributes['uuid']??$r->attributes['certificateId']),$r->input('reason')),'Revocation prepared for blockchain recording.',202); }
    public function recordRevocation(Request $r): void { Response::success($this->certificates->recordRevocation($this->userId($r),(string)($r->attributes['uuid']??$r->attributes['certificateId'])),'Certificate revocation recorded on blockchain.'); }
    public function revocationTransaction(Request $r): void { Response::success($this->certificates->submitRevocation($this->userId($r),(string)($r->attributes['uuid']??$r->attributes['certificateId']),(string)$r->input('transactionHash')),'Certificate revocation confirmed.'); }
    public function bulkValidate(Request $r): void { Response::success($this->bulk->validateUpload($this->file($r)),'Bulk file validated.'); }
    public function bulkCreate(Request $r): void { Response::success($this->bulk->create($this->userId($r),(array)$r->input('rows',[]),$r->input('sourceFileName')),'Bulk issuance processed.',201); }
    public function bulkStatus(Request $r): void { Response::success($this->bulk->status($this->userId($r),(string)$r->attributes['uuid']),'Batch status retrieved.'); }
    public function analytics(Request $r): void { Response::success($this->certificates->analytics($this->userId($r)),'University analytics retrieved.'); }
    public function issuers(Request $r): void { Response::success($this->certificates->issuers($this->userId($r)),'Authorized issuers retrieved.'); }
    private function userId(Request $r): int { $id=$r->attributes['userId']??($r->attributes['user']['id']??null);if(!is_numeric($id))throw new AuthenticationException();return (int)$id; }
    private function file(Request $r): array { $file=$r->files['file']??reset($r->files);return is_array($file)?$file:[]; }
}
