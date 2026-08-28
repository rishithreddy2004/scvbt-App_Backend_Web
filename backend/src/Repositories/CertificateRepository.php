<?php
declare(strict_types=1);
namespace Scvbt\Repositories;

use PDO;
use Scvbt\Config\Database;

final class CertificateRepository
{
    private PDO $pdo;
    public function __construct(Database $database) { $this->pdo = $database->pdo(); }
    public function pdo(): PDO { return $this->pdo; }
    public function notifyStudent(?int $studentId,string $certificateUuid,string $type,string $title,string $message): void { if($studentId===null)return;$s=$this->pdo->prepare('INSERT INTO notifications (uuid,user_id,type,title,message,related_entity_type,related_entity_uuid) VALUES (UUID(),?,?,?,?,\'CERTIFICATE\',?)');$s->execute([$studentId,$type,$title,$message,$certificateUuid]); }

    public function university(int $userId): ?array { $s=$this->pdo->prepare('SELECT u.id,u.uuid,COALESCE(up.name,u.full_name) name,up.wallet_address,up.blockchain_authorized FROM users u LEFT JOIN university_profiles up ON up.user_id=u.id WHERE u.id=? AND u.role=\'UNIVERSITY\'');$s->execute([$userId]);return $s->fetch() ?: null; }
    public function studentByRoll(string $roll, int $universityId): ?int {
        $s = $this->pdo->prepare('SELECT sp.user_id FROM student_profiles sp WHERE sp.roll_number = ? LIMIT 1');
        $s->execute([$roll]);
        $id = $s->fetchColumn();
        return $id === false ? null : (int)$id;
    }
    public function idempotency(int $userId, string $key): ?array { $s=$this->pdo->prepare('SELECT request_hash,resource_uuid FROM idempotency_keys WHERE user_id=? AND idempotency_key=?');$s->execute([$userId,$key]);return $s->fetch() ?: null; }

    public function create(array $data, ?string $idempotencyKey, string $requestHash): array
    {
        $this->pdo->beginTransaction();
        try {
            if (empty($data['studentUserId'])) {
                $data['studentUserId'] = $this->studentByRoll($data['rollNumber'], (int)$data['universityUserId']);
            }
            $sql='INSERT INTO certificates (uuid,student_user_id,university_user_id,student_name,roll_number,degree,programme,grade,passing_year,certificate_type,canonical_data,certificate_hash,status,blockchain_network,chain_id,contract_address) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,\'PENDING\',?,?,?)';
            $s=$this->pdo->prepare($sql);$s->execute([$data['uuid'],$data['studentUserId'],$data['universityUserId'],$data['studentName'],$data['rollNumber'],$data['degree'],$data['programme'],$data['grade'],$data['passingYear'],$data['certificateType'] ?? 'Degree',$data['canonicalData'],$data['certificateHash'],$data['blockchainNetwork'],$data['chainId'],$data['contractAddress']]);
            $id=(int)$this->pdo->lastInsertId();
            $this->event($id,'CREATED','Certificate record created.');$this->event($id,'HASH_GENERATED','Deterministic certificate hash generated.',$data['certificateHash']);
            if ($data['studentUserId'] !== null) {
                $this->notifyStudent(
                    (int)$data['studentUserId'],
                    $data['uuid'],
                    'CERTIFICATE_ISSUED',
                    'New Certificate Issued',
                    $data['degree'] . ' certificate has been issued by your university.'
                );
            }
            if ($idempotencyKey !== null) { $i=$this->pdo->prepare('INSERT INTO idempotency_keys (user_id,idempotency_key,request_hash,resource_uuid) VALUES (?,?,?,?)');$i->execute([$data['universityUserId'],$idempotencyKey,$requestHash,$data['uuid']]); }
            $this->pdo->commit(); return $this->findByUuid($data['uuid']);
        } catch (\Throwable $e) { if($this->pdo->inTransaction())$this->pdo->rollBack();throw $e; }
    }

    public function findByUuid(string $uuid, bool $lock=false): ?array { $s=$this->pdo->prepare($this->selectSql().' WHERE c.uuid=?'.($lock?' FOR UPDATE':''));$s->execute([$uuid]);return $s->fetch() ?: null; }
    public function findByHash(string $hash): ?array { $s=$this->pdo->prepare($this->selectSql().' WHERE c.certificate_hash=?');$s->execute([$hash]);return $s->fetch() ?: null; }
    public function findOwned(string $uuid,int $universityId,bool $lock=false): ?array { $s=$this->pdo->prepare($this->selectSql().' WHERE c.uuid=? AND c.university_user_id=?'.($lock?' FOR UPDATE':''));$s->execute([$uuid,$universityId]);return $s->fetch() ?: null; }
    public function findStudentOwned(string $uuid,int $studentId): ?array { $s=$this->pdo->prepare($this->selectSql().' WHERE c.uuid=? AND c.student_user_id=?');$s->execute([$uuid,$studentId]);return $s->fetch() ?: null; }
    public function byRoll(string $roll,?string $universityUuid,int $limit,int $offset): array {
        $where='c.roll_number=?';$p=[$roll];if($universityUuid){$where.=' AND u.uuid=?';$p[]=$universityUuid;}
        $result = $this->list($where,$p,$limit,$offset);
        
        if (empty($result['items'])) {
            $s = $this->pdo->prepare('SELECT sp.roll_number, sp.degree, u.full_name student_name FROM student_profiles sp JOIN users u ON u.id=sp.user_id WHERE sp.roll_number=?');
            $s->execute([$roll]);
            $sp = $s->fetch();
            if ($sp) {
                return [
                    'items' => [[
                        'id' => null,
                        'uuid' => '',
                        'student_name' => $sp['student_name'],
                        'roll_number' => $sp['roll_number'],
                        'degree' => $sp['degree'],
                        'programme' => $sp['degree'],
                        'grade' => '',
                        'passing_year' => (int)date('Y'),
                        'university_uuid' => '',
                        'university_name' => '',
                        'status' => 'REGISTERED',
                        'certificate_hash' => null,
                        'transaction_hash' => null,
                        'revocation_transaction_hash' => null,
                        'block_number' => null,
                        'issued_at' => null,
                        'revoked_at' => null,
                        'revocation_reason' => null,
                        'created_at' => date('Y-m-d H:i:s')
                    ]],
                    'total' => 1
                ];
            }
        }
        return $result;
    }
    public function studentList(int $studentId,array $filters,int $limit,int $offset): array { $where='c.student_user_id=?';$p=[$studentId];foreach(['status'=>'c.status','year'=>'c.passing_year'] as $k=>$col){if(isset($filters[$k])&&$filters[$k]!==''){$where.=" AND {$col}=?";$p[]=$filters[$k];}}if(!empty($filters['university'])){$where.=' AND u.uuid=?';$p[]=$filters['university'];}return $this->list($where,$p,$limit,$offset); }
    private function list(string $where,array $params,int $limit,int $offset): array { $count=$this->pdo->prepare('SELECT COUNT(*) FROM certificates c JOIN users u ON u.id=c.university_user_id WHERE '.$where);$count->execute($params);$s=$this->pdo->prepare($this->selectSql().' WHERE '.$where.' ORDER BY c.created_at DESC LIMIT '.(int)$limit.' OFFSET '.(int)$offset);$s->execute($params);return ['items'=>$s->fetchAll(),'total'=>(int)$count->fetchColumn()]; }

    public function transition(string $uuid,int $universityId,string $from,string $to,array $fields=[]): bool { $sets=['status=?'];$p=[$to];foreach($fields as $column=>$value){if(!in_array($column,['transaction_hash','revocation_transaction_hash','block_number','issued_at','revoked_at','revocation_reason','pending_revocation_reason'],true))continue;$sets[]="{$column}=?";$p[]=$value;}$p[]=$uuid;$p[]=$universityId;$p[]=$from;$s=$this->pdo->prepare('UPDATE certificates SET '.implode(',',$sets).' WHERE uuid=? AND university_user_id=? AND status=?');$s->execute($p);return $s->rowCount()===1; }
    public function setPendingRevocation(string $uuid,int $universityId,string $reason): bool { $s=$this->pdo->prepare('UPDATE certificates SET pending_revocation_reason=? WHERE uuid=? AND university_user_id=? AND status=\'CONFIRMED\' AND pending_revocation_reason IS NULL');$s->execute([$reason,$uuid,$universityId]);return $s->rowCount()===1; }
    public function transaction(int $certificateId,string $type,string $hash,string $state,int $block,int $confirmations): void { $s=$this->pdo->prepare('INSERT INTO certificate_transactions (certificate_id,type,transaction_hash,state,block_number,confirmations) VALUES (?,?,?,?,?,?) ON DUPLICATE KEY UPDATE state=VALUES(state),block_number=VALUES(block_number),confirmations=VALUES(confirmations)');$s->execute([$certificateId,$type,$hash,$state,$block,$confirmations]); }
    public function transactionStatus(int $certificateId): ?array { $s=$this->pdo->prepare('SELECT state,transaction_hash,block_number,confirmations,updated_at FROM certificate_transactions WHERE certificate_id=? ORDER BY id DESC LIMIT 1');$s->execute([$certificateId]);return $s->fetch() ?: null; }
    public function event(int $id,string $type,string $message,?string $reference=null): void { $s=$this->pdo->prepare('INSERT INTO certificate_events (certificate_id,event_type,public_message,reference_value) VALUES (?,?,?,?)');$s->execute([$id,$type,$message,$reference]); }
    public function timeline(int $id): array { $s=$this->pdo->prepare('SELECT event_type,public_message,reference_value,occurred_at FROM certificate_events WHERE certificate_id=? ORDER BY occurred_at,id');$s->execute([$id]);return $s->fetchAll(); }
    public function dashboard(int $universityId): array { $s=$this->pdo->prepare('SELECT COUNT(*) total,SUM(status=\'CONFIRMED\') confirmed,SUM(status=\'REVOKED\') revoked FROM certificates WHERE university_user_id=?');$s->execute([$universityId]);$summary=$s->fetch();$r=$this->list('c.university_user_id=?',[$universityId],5,0);return ['summary'=>$summary,'recentIssuances'=>$r['items']]; }
    public function analytics(int $universityId): array { $summary=$this->dashboard($universityId)['summary'];$s=$this->pdo->prepare('SELECT DATE_FORMAT(created_at,\'%Y-%m\') month,COUNT(*) count FROM certificates WHERE university_user_id=? GROUP BY month ORDER BY month DESC LIMIT 12');$s->execute([$universityId]);$p=$this->pdo->prepare('SELECT degree programme,COUNT(*) count FROM certificates WHERE university_user_id=? GROUP BY degree ORDER BY count DESC LIMIT 5');$p->execute([$universityId]);$v=$this->pdo->prepare('SELECT COUNT(*) FROM certificate_verifications v JOIN certificates c ON c.id=v.certificate_id WHERE c.university_user_id=?');$v->execute([$universityId]);return ['summary'=>$summary+['verificationCount'=>(int)$v->fetchColumn()],'monthlyIssuanceTrend'=>array_reverse($s->fetchAll()),'topProgrammes'=>$p->fetchAll()]; }
    public function issuers(int $universityId): array { $s=$this->pdo->prepare('SELECT uuid,institution_name,wallet_address,status,authorization_tx_hash,authorized_at,created_at FROM authorized_issuers WHERE university_user_id=? ORDER BY created_at DESC');$s->execute([$universityId]);return $s->fetchAll(); }
    private function selectSql(): string { return 'SELECT c.*,u.uuid university_uuid,COALESCE(up.name,u.full_name) university_name,up.wallet_address university_wallet FROM certificates c JOIN users u ON u.id=c.university_user_id LEFT JOIN university_profiles up ON up.user_id=c.university_user_id'; }
}
