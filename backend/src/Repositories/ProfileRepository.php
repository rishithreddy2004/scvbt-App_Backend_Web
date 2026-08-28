<?php
declare(strict_types=1);

namespace Scvbt\Repositories;

use PDO;
use Scvbt\Config\Database;

final class ProfileRepository
{
    private PDO $pdo;
    public function __construct(Database $database) { $this->pdo = $database->pdo(); }

    public function find(int $userId, string $role): ?array
    {
        $sql = $role === 'STUDENT'
            ? 'SELECT u.id, u.uuid, u.full_name, u.email, u.role, u.email_verified_at, u.created_at, sp.roll_number, sp.degree, sp.batch_start_year, sp.batch_end_year, sp.wallet_address, un.uuid university_uuid, up.name university_name FROM users u LEFT JOIN student_profiles sp ON sp.user_id=u.id LEFT JOIN users un ON un.id=sp.university_id LEFT JOIN university_profiles up ON up.user_id=un.id WHERE u.id=:id AND u.role=\'STUDENT\''
            : 'SELECT u.id, u.uuid, u.full_name, u.email, u.role, u.email_verified_at, u.created_at, COALESCE(up.name, u.full_name) name, up.institution_code, up.location, up.contact_email, up.wallet_address, up.blockchain_authorized, up.authorization_tx_hash, up.authorized_at FROM users u LEFT JOIN university_profiles up ON up.user_id=u.id WHERE u.id=:id AND u.role=\'UNIVERSITY\'';
        $statement = $this->pdo->prepare($sql); $statement->execute(['id' => $userId]);
        return $statement->fetch() ?: null;
    }

    public function update(int $userId, string $role, array $data): void
    {
        $this->pdo->beginTransaction();
        try {
            if (isset($data['fullName'])) { $s=$this->pdo->prepare('UPDATE users SET full_name=:value WHERE id=:id'); $s->execute(['value'=>$data['fullName'],'id'=>$userId]); }
            $map = $role === 'STUDENT'
                ? ['rollNumber'=>'roll_number','degree'=>'degree','batchStartYear'=>'batch_start_year','batchEndYear'=>'batch_end_year']
                : ['name'=>'name','location'=>'location','contactEmail'=>'contact_email'];
            $profile = array_intersect_key($data, $map);
            if ($profile !== []) {
                $table = $role === 'STUDENT' ? 'student_profiles' : 'university_profiles';
                $sets=[]; $params=['id'=>$userId];
                foreach ($profile as $key=>$value) { $column=$map[$key]; $sets[]="{$column}=:{$column}"; $params[$column]=$value; }
                $s=$this->pdo->prepare("UPDATE {$table} SET ".implode(', ',$sets).' WHERE user_id=:id'); $s->execute($params);
            }
            $this->pdo->commit();
        } catch (\Throwable $e) { if ($this->pdo->inTransaction()) $this->pdo->rollBack(); throw $e; }
    }

    public function getWalletAddress(int $userId, string $role): ?string
    {
        $table = $role === 'STUDENT' ? 'student_profiles' : 'university_profiles';
        $s = $this->pdo->prepare("SELECT wallet_address FROM {$table} WHERE user_id=:id");
        $s->execute(['id' => $userId]);
        $value = $s->fetchColumn();
        return ($value === false || $value === null || $value === '') ? null : (string) $value;
    }

    public function storeWallet(int $userId, string $role, string $address, ?string $encryptedKey): void
    {
        $table = $role === 'STUDENT' ? 'student_profiles' : 'university_profiles';
        $s = $this->pdo->prepare(
            "UPDATE {$table} SET wallet_address=:addr, encrypted_private_key=:key WHERE user_id=:id"
        );
        $s->execute(['addr' => $address, 'key' => $encryptedKey, 'id' => $userId]);
    }

    public function updateWallet(int $userId, string $role, string $wallet): bool
    {
        if ($role === 'UNIVERSITY') {
            $s=$this->pdo->prepare('UPDATE university_profiles SET wallet_address=:wallet WHERE user_id=:id AND blockchain_authorized=0');
            $s->execute(['wallet'=>$wallet,'id'=>$userId]);
            $check=$this->pdo->prepare('SELECT 1 FROM university_profiles WHERE user_id=:id AND blockchain_authorized=0');$check->execute(['id'=>$userId]);return (bool)$check->fetchColumn();
        }
        $s=$this->pdo->prepare('UPDATE student_profiles SET wallet_address=:wallet WHERE user_id=:id');
        $s->execute(['wallet'=>$wallet,'id'=>$userId]);
        $check=$this->pdo->prepare('SELECT 1 FROM student_profiles WHERE user_id=:id');$check->execute(['id'=>$userId]);return (bool)$check->fetchColumn();
    }

    public function studentDashboard(int $userId): array
    {
        $this->pdo->prepare('UPDATE certificates c JOIN student_profiles sp ON sp.roll_number = c.roll_number SET c.student_user_id = sp.user_id WHERE c.student_user_id IS NULL AND sp.user_id = :id')->execute(['id' => $userId]);
        $this->pdo->prepare('INSERT INTO notifications (uuid, user_id, type, title, message, related_entity_type, related_entity_uuid) SELECT UUID(), sp.user_id, \'CERTIFICATE_ISSUED\', \'New Certificate Issued\', CONCAT(c.degree, \' certificate has been issued by your university.\'), \'CERTIFICATE\', c.uuid FROM certificates c JOIN student_profiles sp ON sp.roll_number = c.roll_number LEFT JOIN notifications n ON n.user_id = sp.user_id AND n.related_entity_uuid = c.uuid AND n.type = \'CERTIFICATE_ISSUED\' WHERE sp.user_id = :id AND n.id IS NULL')->execute(['id' => $userId]);

        $s=$this->pdo->prepare("SELECT COUNT(*) total_credentials, SUM(status='CONFIRMED') verified_credentials FROM certificates c WHERE c.student_user_id=:id"); $s->execute(['id'=>$userId]); $summary=$s->fetch();
        $v=$this->pdo->prepare('SELECT COUNT(*) FROM certificate_verifications cv JOIN certificates c ON c.id=cv.certificate_id WHERE c.student_user_id=:id'); $v->execute(['id'=>$userId]);
        $r=$this->pdo->prepare('SELECT c.uuid,c.student_name,c.roll_number,c.degree,c.grade,c.certificate_type,c.passing_year,c.certificate_hash,c.transaction_hash blockchain_tx_hash,c.status,c.issued_at,c.created_at,COALESCE(up.name,u_uni.full_name) university_name FROM certificates c LEFT JOIN university_profiles up ON up.user_id=c.university_user_id JOIN users u_uni ON u_uni.id=c.university_user_id WHERE c.student_user_id=:id ORDER BY c.created_at DESC LIMIT 5'); $r->execute(['id'=>$userId]);
        return ['summary'=>['totalCredentials'=>(int)$summary['total_credentials'],'verifiedCredentials'=>(int)$summary['verified_credentials'],'verificationCount'=>(int)$v->fetchColumn()],'recentCredentials'=>$r->fetchAll()];
    }

    public function studentActivity(int $userId, int $limit, int $offset): array
    {
        $count=$this->pdo->prepare('SELECT COUNT(*) FROM certificate_events ce JOIN certificates c ON c.id=ce.certificate_id WHERE c.student_user_id=:id'); $count->execute(['id'=>$userId]);
        $s=$this->pdo->prepare('SELECT ce.event_type,ce.public_message,ce.occurred_at,c.uuid certificate_uuid,c.degree FROM certificate_events ce JOIN certificates c ON c.id=ce.certificate_id WHERE c.student_user_id=:id ORDER BY ce.occurred_at DESC,ce.id DESC LIMIT :limit OFFSET :offset');
        $s->bindValue(':id',$userId,PDO::PARAM_INT); $s->bindValue(':limit',$limit,PDO::PARAM_INT); $s->bindValue(':offset',$offset,PDO::PARAM_INT); $s->execute();
        return ['items'=>$s->fetchAll(),'total'=>(int)$count->fetchColumn()];
    }

    public function searchCertificates(int $userId, string $role, array $filters, int $limit, int $offset): array
    {
        if ($role === 'STUDENT') {
            $this->pdo->prepare('UPDATE certificates c JOIN student_profiles sp ON sp.roll_number = c.roll_number SET c.student_user_id = sp.user_id WHERE c.student_user_id IS NULL AND sp.user_id = :id')->execute(['id' => $userId]);
        }
        $where=[$role==='STUDENT'?'c.student_user_id=:user_id':'c.university_user_id=:user_id']; $params=['user_id'=>$userId];
        if ($filters['q'] !== '') {
            $where[]='(c.student_name LIKE :q1 OR c.roll_number LIKE :q2 OR c.degree LIKE :q3 OR c.certificate_hash LIKE :q4)';
            $qVal='%'.$filters['q'].'%';
            $params['q1']=$qVal; $params['q2']=$qVal; $params['q3']=$qVal; $params['q4']=$qVal;
        }
        if ($filters['status'] !== null) { $where[]='c.status=:status'; $params['status']=$filters['status']; }
        if ($filters['year'] !== null) { $where[]='c.passing_year=:year'; $params['year']=$filters['year']; }
        $predicate=implode(' AND ',$where);
        $count=$this->pdo->prepare("SELECT COUNT(*) FROM certificates c WHERE {$predicate}"); $count->execute($params);
        $sql="SELECT c.uuid,c.student_name,c.roll_number,c.degree,c.grade,c.certificate_type,c.passing_year,c.status,c.certificate_hash,c.transaction_hash blockchain_tx_hash,c.issued_at,c.created_at,COALESCE(up.name,u_uni.full_name) university_name FROM certificates c LEFT JOIN university_profiles up ON up.user_id=c.university_user_id JOIN users u_uni ON u_uni.id=c.university_user_id WHERE {$predicate} ORDER BY c.created_at DESC,c.id DESC LIMIT :limit OFFSET :offset";
        $s=$this->pdo->prepare($sql); foreach($params as $key=>$value) $s->bindValue(':'.$key,$value,is_int($value)?PDO::PARAM_INT:PDO::PARAM_STR); $s->bindValue(':limit',$limit,PDO::PARAM_INT); $s->bindValue(':offset',$offset,PDO::PARAM_INT); $s->execute();
        return ['items'=>$s->fetchAll(),'total'=>(int)$count->fetchColumn()];
    }
}
