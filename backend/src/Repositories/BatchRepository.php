<?php
declare(strict_types=1);
namespace Scvbt\Repositories;

use PDO;
use Ramsey\Uuid\Uuid;
use Scvbt\Config\Database;

final class BatchRepository
{
    private PDO $pdo;
    public function __construct(Database $database){$this->pdo=$database->pdo();}
    public function create(int $universityId,?string $source,int $total,string $status): array { $uuid=Uuid::uuid4()->toString();$s=$this->pdo->prepare('INSERT INTO certificate_batches (uuid,university_user_id,source_file_name,total_count,status) VALUES (?,?,?,?,?)');$s->execute([$uuid,$universityId,$source,$total,$status]);return ['id'=>(int)$this->pdo->lastInsertId(),'uuid'=>$uuid]; }
    public function item(int $batchId,int $row,string $status,?string $error=null,?string $certificateUuid=null): void { $certificateId=null;if($certificateUuid!==null){$lookup=$this->pdo->prepare('SELECT id FROM certificates WHERE uuid=?');$lookup->execute([$certificateUuid]);$found=$lookup->fetchColumn();$certificateId=$found===false?null:(int)$found;}$s=$this->pdo->prepare('INSERT INTO certificate_batch_items (batch_id,source_row_number,certificate_id,status,error_message) VALUES (?,?,?,?,?)');$s->execute([$batchId,$row,$certificateId,$status,$error]); }
    public function finish(int $id,int $completed,int $failed): void { $status=$failed===0?'COMPLETED':($completed===0?'FAILED':'PARTIAL');$s=$this->pdo->prepare('UPDATE certificate_batches SET completed_count=?,failed_count=?,status=? WHERE id=?');$s->execute([$completed,$failed,$status,$id]); }
    public function owned(string $uuid,int $universityId): ?array { $s=$this->pdo->prepare('SELECT uuid,total_count total,completed_count completed,(total_count-completed_count-failed_count) remaining,failed_count failed,status,created_at,updated_at FROM certificate_batches WHERE uuid=? AND university_user_id=?');$s->execute([$uuid,$universityId]);return $s->fetch() ?: null; }
}
