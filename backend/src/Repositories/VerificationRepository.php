<?php
declare(strict_types=1);
namespace Scvbt\Repositories;

use PDO;
use Scvbt\Config\Database;

final class VerificationRepository
{
    private PDO $pdo;
    public function __construct(Database $database){$this->pdo=$database->pdo();}
    public function record(?int $certificateId,string $method,string $result,?string $ipHash,?int $userId): void { $s=$this->pdo->prepare('INSERT INTO certificate_verifications (certificate_id,verification_method,result,ip_hash,authenticated_user_id) VALUES (?,?,?,?,?)');$s->execute([$certificateId,$method,$result,$ipHash,$userId]);if($certificateId!==null){$e=$this->pdo->prepare('INSERT INTO certificate_events (certificate_id,event_type,public_message) VALUES (?,\'VERIFIED\',\'Certificate verification completed.\')');$e->execute([$certificateId]);} }
}
