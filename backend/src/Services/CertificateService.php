<?php
declare(strict_types=1);
namespace Scvbt\Services;

use Ramsey\Uuid\Uuid;
use Scvbt\Blockchain\BlockchainFactory;
use Scvbt\Blockchain\CertificateHashService;
use Scvbt\Blockchain\CertificateStateMachine;
use Scvbt\Config\Env;
use Scvbt\Exceptions\AuthorizationException;
use Scvbt\Exceptions\ConflictException;
use Scvbt\Exceptions\NotFoundException;
use Scvbt\Repositories\CertificateRepository;
use Scvbt\Utils\Pagination;
use Scvbt\Validators\CertificateValidator;

final class CertificateService
{
    private CertificateRepository $certificates;
    private CertificateValidator $validator;
    private CertificateHashService $hashes;
    private CertificateStateMachine $states;
    private $blockchain;
    public function __construct(CertificateRepository $certificates,CertificateValidator $validator,CertificateHashService $hashes,CertificateStateMachine $states,BlockchainFactory $factory){$this->certificates=$certificates;$this->validator=$validator;$this->hashes=$hashes;$this->states=$states;$this->blockchain=$factory->create();}

    public function issue(int $universityId,array $input,?string $idempotencyKey): array
    {
        $university=$this->certificates->university($universityId);if(!$university)throw new AuthorizationException();
        if(!is_string($university['wallet_address'])||!preg_match('/^0x[a-fA-F0-9]{40}$/',$university['wallet_address'])){
            $university['wallet_address']=Env::string('BLOCKCHAIN_SENDER_ADDRESS','0xf39fd6e51aad88f6f4ce6ab8827279cfffb92266');
        }
        $data=$this->validator->issuance($input);$canonical=$this->hashes->canonicalize($data,$university['uuid']);$hash=$this->hashes->hash($canonical);$requestHash=hash('sha256',$canonical);
        if($idempotencyKey!==null){$idempotencyKey=trim($idempotencyKey);if($idempotencyKey===''||strlen($idempotencyKey)>100)throw new ConflictException('Invalid Idempotency-Key.');$existing=$this->certificates->idempotency($universityId,$idempotencyKey);if($existing){if(!hash_equals($existing['request_hash'],$requestHash))throw new ConflictException('Idempotency-Key was already used for another request.');return $this->detail($this->required($existing['resource_uuid']));}}
        $data += ['uuid'=>Uuid::uuid4()->toString(),'studentUserId'=>$this->certificates->studentByRoll($data['rollNumber'],$universityId),'universityUserId'=>$universityId,'canonicalData'=>$canonical,'certificateHash'=>$hash,'blockchainNetwork'=>Env::string('BLOCKCHAIN_NETWORK_NAME','Polygon Amoy'),'chainId'=>Env::int('BLOCKCHAIN_CHAIN_ID',80002),'contractAddress'=>strtolower(Env::string('CONTRACT_ADDRESS','0x0000000000000000000000000000000000000000'))];
        try{return $this->detail($this->certificates->create($data,$idempotencyKey,$requestHash));}catch(\PDOException $e){if($e->getCode()==='23000')throw new ConflictException('This certificate has already been prepared.');throw $e;}
    }

    public function submitTransaction(int $universityId,string $uuid,string $hash): array
    {
        $hash=$this->validator->transactionHash($hash);$c=$this->owned($uuid,$universityId);$this->states->assertTransition($c['status'],'CONFIRMED');$receipt=$this->blockchain->verifyCertificateTransaction($hash,$c['certificate_hash'],$c['university_wallet']);
        $pdo=$this->certificates->pdo();$pdo->beginTransaction();try{if(!$this->certificates->transition($uuid,$universityId,'PENDING','CONFIRMED',['transaction_hash'=>$hash,'block_number'=>$receipt['blockNumber'],'issued_at'=>gmdate('Y-m-d H:i:s')]))throw new ConflictException('Certificate state changed before confirmation.');$this->certificates->transaction((int)$c['id'],'ISSUANCE',$hash,'CONFIRMED',(int)$receipt['blockNumber'],(int)$receipt['confirmations']);$this->certificates->event((int)$c['id'],'BLOCKCHAIN_CONFIRMED','Certificate issuance confirmed on blockchain.',$hash);$this->certificates->notifyStudent($c['student_user_id']===null?null:(int)$c['student_user_id'],$uuid,'TRANSACTION_CONFIRMED','Certificate confirmed',$c['degree'].' is confirmed on the blockchain.');$pdo->commit();}catch(\Throwable $e){if($pdo->inTransaction())$pdo->rollBack();throw $e;}return $this->detail($this->required($uuid));
    }

    public function recordTransaction(int $universityId,string $uuid): array
    {
        $c=$this->owned($uuid,$universityId);$this->states->assertTransition($c['status'],'CONFIRMED');$receipt=$this->blockchain->recordCertificate($c['certificate_hash'],$c['university_wallet']);
        return $this->confirmIssuance($uuid,$universityId,(string)$receipt['transactionHash'],$receipt,$c);
    }

    public function prepareRevocation(int $universityId,string $uuid,string $reason): array { $reason=$this->validator->revocationReason($reason);$c=$this->owned($uuid,$universityId);if($c['status']!=='CONFIRMED')throw new ConflictException('Only confirmed certificates can be revoked.');if(!$this->certificates->setPendingRevocation($uuid,$universityId,$reason))throw new ConflictException('A revocation is already pending.');$this->certificates->event((int)$c['id'],'REVOCATION_REQUESTED','Certificate revocation requested.');return ['certificateId'=>$uuid,'certificateHash'=>$c['certificate_hash'],'reason'=>$reason,'state'=>'PENDING_SIGNATURE']; }
    public function submitRevocation(int $universityId,string $uuid,string $hash): array { $hash=$this->validator->transactionHash($hash);$c=$this->owned($uuid,$universityId);if($c['status']!=='CONFIRMED'||empty($c['pending_revocation_reason']))throw new ConflictException('Prepare the revocation before submitting its transaction.');$receipt=$this->blockchain->verifyRevocationTransaction($hash,$c['certificate_hash']);$this->states->assertTransition('CONFIRMED','REVOKED');$pdo=$this->certificates->pdo();$pdo->beginTransaction();try{if(!$this->certificates->transition($uuid,$universityId,'CONFIRMED','REVOKED',['revocation_transaction_hash'=>$hash,'revoked_at'=>gmdate('Y-m-d H:i:s'),'revocation_reason'=>$c['pending_revocation_reason'],'pending_revocation_reason'=>null]))throw new ConflictException('Certificate state changed before revocation confirmation.');$this->certificates->transaction((int)$c['id'],'REVOCATION',$hash,'CONFIRMED',(int)$receipt['blockNumber'],(int)$receipt['confirmations']);$this->certificates->event((int)$c['id'],'REVOKED','Certificate revocation confirmed on blockchain.',$hash);$this->certificates->notifyStudent($c['student_user_id']===null?null:(int)$c['student_user_id'],$uuid,'CERTIFICATE_REVOKED','Certificate revoked',$c['degree'].' has been revoked by the issuing university.');$pdo->commit();}catch(\Throwable $e){if($pdo->inTransaction())$pdo->rollBack();throw $e;}return $this->detail($this->required($uuid)); }
    public function recordRevocation(int $universityId,string $uuid): array { $c=$this->owned($uuid,$universityId);if($c['status']!=='CONFIRMED'||empty($c['pending_revocation_reason']))throw new ConflictException('Prepare the revocation before recording it.');$receipt=$this->blockchain->recordRevocation($c['certificate_hash']);return $this->confirmRevocation($uuid,$universityId,(string)$receipt['transactionHash'],$receipt,$c); }
    public function transactionStatus(int $userId,string $role,string $uuid): array { $c=$this->forUser($uuid,$userId,$role);$tx=$this->certificates->transactionStatus((int)$c['id']);return $tx?['state'=>$tx['state'],'transactionHash'=>$tx['transaction_hash'],'blockNumber'=>$tx['block_number']===null?null:(int)$tx['block_number'],'confirmations'=>(int)$tx['confirmations'],'updatedAt'=>$this->iso($tx['updated_at'])]:['state'=>'PENDING','transactionHash'=>null,'blockNumber'=>null,'confirmations'=>0]; }
    public function studentList(int $studentId,array $query): array { $p=Pagination::from($query);$r=$this->certificates->studentList($studentId,$query,$p['limit'],$p['offset']);return Pagination::result(array_map([$this,'summary'],$r['items']),$r['total'],$p); }
    public function studentDetail(int $studentId,string $uuid): array { $c=$this->certificates->findStudentOwned($this->validator->uuid($uuid),$studentId);if(!$c)throw new NotFoundException('Certificate not found.');return $this->detail($c); }
    public function timeline(int $userId,string $role,string $uuid): array { $c=$this->forUser($uuid,$userId,$role);return array_map(function(array $e){return ['type'=>$e['event_type'],'message'=>$e['public_message'],'reference'=>$e['reference_value'],'occurredAt'=>$this->iso($e['occurred_at'])];},$this->certificates->timeline((int)$c['id'])); }
    public function share(int $userId,string $role,string $uuid, ?string $host = null): array { $c=$this->forUser($uuid,$userId,$role);$url=rtrim(Env::string('APP_URL','http://localhost:3000'),'/');if($host){$ip=explode(':',$host)[0];if($ip!=='localhost'&&$ip!=='127.0.0.1')$url='http://'.$ip.':3000';}$url.='/?uuid='.$c['uuid'];return ['verificationUrl'=>$url,'certificateHash'=>$c['certificate_hash'],'qrPayload'=>'scvbt://verify?uuid='.$c['uuid'],'certificate'=>$this->publicDto($c)]; }
    public function jsonDownload(int $userId,string $role,string $uuid): string { return json_encode($this->publicDto($this->forUser($uuid,$userId,$role)),JSON_PRETTY_PRINT|JSON_UNESCAPED_SLASHES|JSON_THROW_ON_ERROR); }
    public function detailForUser(int $userId,string $role,string $uuid): array { return $this->publicDto($this->forUser($uuid,$userId,$role)); }
    public function lookupStudent(string $roll): array {
        $roll = trim($roll);
        if ($roll === '') return ['found' => false];
        $pdo = $this->certificates->pdo();
        $s = $pdo->prepare('SELECT u.full_name student_name, sp.roll_number, sp.degree FROM student_profiles sp JOIN users u ON u.id = sp.user_id WHERE sp.roll_number = ? LIMIT 1');
        $s->execute([$roll]);
        $row = $s->fetch(\PDO::FETCH_ASSOC);
        if ($row) {
            return ['found' => true, 'studentName' => $row['student_name'], 'rollNumber' => $row['roll_number'], 'degree' => $row['degree']];
        }
        $s2 = $pdo->prepare('SELECT student_name, roll_number, degree FROM certificates WHERE roll_number = ? ORDER BY id DESC LIMIT 1');
        $s2->execute([$roll]);
        $row2 = $s2->fetch(\PDO::FETCH_ASSOC);
        if ($row2) {
            return ['found' => true, 'studentName' => $row2['student_name'], 'rollNumber' => $row2['roll_number'], 'degree' => $row2['degree']];
        }
        return ['found' => false];
    }
    public function dashboard(int $universityId): array { $d=$this->certificates->dashboard($universityId);$d['recentIssuances']=array_map([$this,'summary'],$d['recentIssuances']);return $d; }
    public function analytics(int $universityId): array { return $this->certificates->analytics($universityId); }
    public function issuers(int $universityId): array { $u=$this->certificates->university($universityId);if(!$u)throw new AuthorizationException();return ['managementEnabled'=>false,'message'=>'Issuer changes require contract-owner authorization and are read-only for University accounts.','items'=>array_map([$this,'issuerDto'],$this->certificates->issuers($universityId))]; }
    public function publicDto(array $c): array { return ['id'=>$c['uuid'],'studentName'=>$c['student_name'],'rollNumber'=>$c['roll_number'],'degree'=>$c['degree'],'programme'=>$c['programme'],'certificateType'=>$c['certificate_type'] ?? 'Degree','grade'=>$c['grade'],'passingYear'=>(int)$c['passing_year'],'university'=>['id'=>$c['university_uuid'],'name'=>$c['university_name']],'status'=>$c['status'],'certificateHash'=>$c['certificate_hash'],'transactionHash'=>$c['transaction_hash'],'revocationTransactionHash'=>$c['revocation_transaction_hash'],'blockNumber'=>$c['block_number']===null?null:(int)$c['block_number'],'issuedAt'=>$this->iso($c['issued_at']),'revokedAt'=>$this->iso($c['revoked_at']),'revocationReason'=>$c['revocation_reason']]; }
    private function detail(array $c): array { return $this->publicDto($c)+['transactionStatus'=>$this->certificates->transactionStatus((int)$c['id'])]; }
    private function summary(array $c): array { return ['id'=>$c['uuid'],'uuid'=>$c['uuid'],'studentName'=>$c['student_name'],'rollNumber'=>$c['roll_number'],'degree'=>$c['degree'],'certificateType'=>$c['certificate_type'] ?? 'Degree','passingYear'=>(int)$c['passing_year'],'university'=>$c['university_name'],'status'=>$c['status'],'createdAt'=>$this->iso($c['created_at']),'certificateHash'=>$c['certificate_hash'],'blockchainTxHash'=>$c['transaction_hash']]; }
    private function issuerDto(array $i): array { return ['id'=>$i['uuid'],'institutionName'=>$i['institution_name'],'walletAddress'=>$i['wallet_address'],'status'=>$i['status'],'authorizationTxHash'=>$i['authorization_tx_hash'],'authorizedAt'=>$this->iso($i['authorized_at']),'createdAt'=>$this->iso($i['created_at'])]; }
    private function required(string $uuid): array { $c=$this->certificates->findByUuid($this->validator->uuid($uuid));if(!$c)throw new NotFoundException('Certificate not found.');return $c; }
    private function owned(string $uuid,int $uid): array { $c=$this->certificates->findOwned($this->validator->uuid($uuid),$uid);if(!$c)throw new NotFoundException('Certificate not found.');return $c; }
    private function forUser(string $uuid,int $userId,string $role): array { $uuid=$this->validator->uuid($uuid);$c=$role==='UNIVERSITY'?$this->certificates->findOwned($uuid,$userId):($role==='STUDENT'?$this->certificates->findStudentOwned($uuid,$userId):null);if(!$c)throw new NotFoundException('Certificate not found.');return $c; }
    private function iso(?string $value): ?string { return $value===null?null:gmdate('Y-m-d\TH:i:s\Z',strtotime($value.' UTC')); }
    private function confirmIssuance(string $uuid,int $universityId,string $hash,array $receipt,array $c): array { $pdo=$this->certificates->pdo();$pdo->beginTransaction();try{if(!$this->certificates->transition($uuid,$universityId,'PENDING','CONFIRMED',['transaction_hash'=>$hash,'block_number'=>$receipt['blockNumber'],'issued_at'=>gmdate('Y-m-d H:i:s')]))throw new ConflictException('Certificate state changed before confirmation.');$this->certificates->transaction((int)$c['id'],'ISSUANCE',$hash,'CONFIRMED',(int)$receipt['blockNumber'],(int)$receipt['confirmations']);$this->certificates->event((int)$c['id'],'BLOCKCHAIN_CONFIRMED','Certificate issuance confirmed on blockchain.',$hash);$this->certificates->notifyStudent($c['student_user_id']===null?null:(int)$c['student_user_id'],$uuid,'TRANSACTION_CONFIRMED','Certificate confirmed',$c['degree'].' is confirmed on the blockchain.');$pdo->commit();}catch(\Throwable $e){if($pdo->inTransaction())$pdo->rollBack();throw $e;}return $this->detail($this->required($uuid)); }
    private function confirmRevocation(string $uuid,int $universityId,string $hash,array $receipt,array $c): array { $this->states->assertTransition('CONFIRMED','REVOKED');$pdo=$this->certificates->pdo();$pdo->beginTransaction();try{if(!$this->certificates->transition($uuid,$universityId,'CONFIRMED','REVOKED',['revocation_transaction_hash'=>$hash,'revoked_at'=>gmdate('Y-m-d H:i:s'),'revocation_reason'=>$c['pending_revocation_reason'],'pending_revocation_reason'=>null]))throw new ConflictException('Certificate state changed before revocation confirmation.');$this->certificates->transaction((int)$c['id'],'REVOCATION',$hash,'CONFIRMED',(int)$receipt['blockNumber'],(int)$receipt['confirmations']);$this->certificates->event((int)$c['id'],'REVOKED','Certificate revocation confirmed on blockchain.',$hash);$this->certificates->notifyStudent($c['student_user_id']===null?null:(int)$c['student_user_id'],$uuid,'CERTIFICATE_REVOKED','Certificate revoked',$c['degree'].' has been revoked by the issuing university.');$pdo->commit();}catch(\Throwable $e){if($pdo->inTransaction())$pdo->rollBack();throw $e;}return $this->detail($this->required($uuid)); }
}
