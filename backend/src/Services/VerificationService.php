<?php
declare(strict_types=1);
namespace Scvbt\Services;

use Scvbt\Repositories\CertificateRepository;
use Scvbt\Repositories\VerificationRepository;
use Scvbt\Utils\Pagination;
use Scvbt\Validators\CertificateValidator;

final class VerificationService
{
    private CertificateRepository $certificates;private VerificationRepository $verifications;private CertificateValidator $validator;private CertificateService $service;
    public function __construct(CertificateRepository $certificates,VerificationRepository $verifications,CertificateValidator $validator,CertificateService $service){$this->certificates=$certificates;$this->verifications=$verifications;$this->validator=$validator;$this->service=$service;}
    public function hash(string $hash,string $ip,?int $userId=null): array { return $this->single($this->certificates->findByHash($this->validator->certificateHash($hash)),'HASH',$ip,$userId); }
    public function qr(string $uuid,string $ip,?int $userId=null): array { return $this->single($this->certificates->findByUuid($this->validator->uuid($uuid)),'QR',$ip,$userId); }
    public function roll(string $roll,?string $universityUuid,array $query,string $ip,?int $userId=null): array { $roll=trim($roll);if($roll===''||strlen($roll)>64)throw new \Scvbt\Exceptions\ValidationException(['rollNumber'=>'Enter a valid roll number.']);if($universityUuid!==null)$this->validator->uuid($universityUuid);$p=Pagination::from($query);$r=$this->certificates->byRoll($roll,$universityUuid,$p['limit'],$p['offset']);foreach($r['items'] as $c){ $certId = isset($c['id']) && is_numeric($c['id']) && (int)$c['id'] > 0 ? (int)$c['id'] : null; $this->verifications->record($certId,'ROLL_NUMBER',$c['status']==='REVOKED'?'REVOKED':($c['status']==='REGISTERED'?'VALID':'VALID'),$this->ipHash($ip),$userId); } if($r['items']===[])$this->verifications->record(null,'ROLL_NUMBER','NOT_FOUND',$this->ipHash($ip),$userId);return Pagination::result(array_map([$this->service,'publicDto'],$r['items']),$r['total'],$p); }
    private function single(?array $c,string $method,string $ip,?int $uid): array { $result=$c===null||!in_array($c['status'],['CONFIRMED','REVOKED'],true)?'NOT_FOUND':($c['status']==='REVOKED'?'REVOKED':'VALID');$this->verifications->record($result==='NOT_FOUND'?null:(int)$c['id'],$method,$result,$this->ipHash($ip),$uid);return ['verificationStatus'=>$result,'certificate'=>$result==='NOT_FOUND'?null:$this->service->publicDto($c),'verifiedAt'=>gmdate('c')]; }
    private function ipHash(string $ip): string { return hash_hmac('sha256',$ip,\Scvbt\Config\Env::string('IP_HASH_SECRET',\Scvbt\Config\Env::string('JWT_SECRET','local-development-only'))); }
}
