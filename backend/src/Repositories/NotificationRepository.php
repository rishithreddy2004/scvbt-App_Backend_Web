<?php
declare(strict_types=1);
namespace Scvbt\Repositories;

use PDO;
use Ramsey\Uuid\Uuid;
use Scvbt\Config\Database;

final class NotificationRepository
{
    private PDO $pdo;
    public function __construct(Database $database) { $this->pdo=$database->pdo(); }
    public function paginate(int $userId,int $limit,int $offset): array
    {
        $c=$this->pdo->prepare('SELECT COUNT(*) FROM notifications WHERE user_id=:id'); $c->execute(['id'=>$userId]);
        $s=$this->pdo->prepare('SELECT uuid,type,title,message,related_entity_type,related_entity_uuid,read_at,created_at FROM notifications WHERE user_id=:id ORDER BY created_at DESC,id DESC LIMIT :limit OFFSET :offset');
        $s->bindValue(':id',$userId,PDO::PARAM_INT); $s->bindValue(':limit',$limit,PDO::PARAM_INT); $s->bindValue(':offset',$offset,PDO::PARAM_INT); $s->execute();
        return ['items'=>$s->fetchAll(),'total'=>(int)$c->fetchColumn()];
    }
    public function markRead(int $userId,string $uuid): bool { $s=$this->pdo->prepare('UPDATE notifications SET read_at=COALESCE(read_at,UTC_TIMESTAMP()) WHERE user_id=:id AND uuid=:uuid'); $s->execute(['id'=>$userId,'uuid'=>$uuid]); return $s->rowCount()>0 || $this->owned($userId,$uuid); }
    public function markAllRead(int $userId): int { $s=$this->pdo->prepare('UPDATE notifications SET read_at=UTC_TIMESTAMP() WHERE user_id=:id AND read_at IS NULL'); $s->execute(['id'=>$userId]); return $s->rowCount(); }
    public function preferences(int $userId): array
    {
        $s=$this->pdo->prepare('SELECT certificate_issued,certificate_verified,certificate_revoked,network_activity,updated_at FROM notification_preferences WHERE user_id=:id'); $s->execute(['id'=>$userId]);
        $row=$s->fetch(); if ($row) return $row;
        $i=$this->pdo->prepare('INSERT IGNORE INTO notification_preferences (user_id) VALUES (:id)'); $i->execute(['id'=>$userId]);
        return ['certificate_issued'=>1,'certificate_verified'=>1,'certificate_revoked'=>1,'network_activity'=>1,'updated_at'=>null];
    }
    public function updatePreferences(int $userId,array $data): array
    {
        $this->preferences($userId); $map=['certificateIssued'=>'certificate_issued','certificateVerified'=>'certificate_verified','certificateRevoked'=>'certificate_revoked','networkActivity'=>'network_activity'];
        $sets=[];$params=['id'=>$userId]; foreach($data as $key=>$value){$column=$map[$key];$sets[]="{$column}=:{$column}";$params[$column]=$value?1:0;}
        $s=$this->pdo->prepare('UPDATE notification_preferences SET '.implode(', ',$sets).' WHERE user_id=:id');$s->execute($params);return $this->preferences($userId);
    }
    public function create(int $userId,string $type,string $title,string $message,?string $entityType=null,?string $entityUuid=null): void
    { $s=$this->pdo->prepare('INSERT INTO notifications(uuid,user_id,type,title,message,related_entity_type,related_entity_uuid) VALUES(:uuid,:user,:type,:title,:message,:entity_type,:entity_uuid)');$s->execute(['uuid'=>Uuid::uuid4()->toString(),'user'=>$userId,'type'=>$type,'title'=>$title,'message'=>$message,'entity_type'=>$entityType,'entity_uuid'=>$entityUuid]); }
    private function owned(int $userId,string $uuid): bool { $s=$this->pdo->prepare('SELECT 1 FROM notifications WHERE user_id=:id AND uuid=:uuid');$s->execute(['id'=>$userId,'uuid'=>$uuid]);return (bool)$s->fetchColumn(); }
}
