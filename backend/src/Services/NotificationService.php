<?php
declare(strict_types=1);
namespace Scvbt\Services;

use Ramsey\Uuid\Uuid;
use Scvbt\Exceptions\NotFoundException;
use Scvbt\Exceptions\ValidationException;
use Scvbt\Repositories\NotificationRepository;

final class NotificationService
{
    private NotificationRepository $repository;
    public function __construct(NotificationRepository $repository) { $this->repository=$repository; }
    public function list(int $userId,array $query): array { [$p,$l]=$this->pagination($query);$r=$this->repository->paginate($userId,$l,($p-1)*$l);return['items'=>array_map([$this, 'map'],$r['items']),'pagination'=>['page'=>$p,'limit'=>$l,'total'=>$r['total'],'totalPages'=>(int)ceil($r['total']/$l)]]; }
    public function read(int $userId,string $uuid): array { if(!Uuid::isValid($uuid))throw new ValidationException(['notificationId'=>'Invalid notification identifier.']);if(!$this->repository->markRead($userId,$uuid))throw new NotFoundException('Notification not found.');return['id'=>$uuid,'read'=>true]; }
    public function readAll(int $userId): array { return['updated'=>$this->repository->markAllRead($userId)]; }
    public function preferences(int $userId): array { return $this->map($this->repository->preferences($userId)); }
    public function updatePreferences(int $userId,array $input): array { $allowed=['certificateIssued','certificateVerified','certificateRevoked','networkActivity'];$data=array_intersect_key($input,array_flip($allowed));$errors=[];foreach($data as $k=>$v)if(!is_bool($v))$errors[$k]='Must be a boolean.';if($data===[]&&$errors===[])$errors['preferences']='Provide at least one preference.';if($errors)throw new ValidationException($errors);return $this->map($this->repository->updatePreferences($userId,$data)); }
    private function pagination(array $q): array{$p=filter_var($q['page']??1,FILTER_VALIDATE_INT);$l=filter_var($q['limit']??20,FILTER_VALIDATE_INT);if($p===false||$p<1)throw new ValidationException(['page'=>'Page must be at least 1.']);if($l===false||$l<1||$l>100)throw new ValidationException(['limit'=>'Limit must be between 1 and 100.']);return[$p,$l];}
    public function map(array $r): array{$out=[];foreach($r as $k=>$v){$key=lcfirst(str_replace('_','',ucwords((string)$k,'_')));if(in_array($key,['certificateIssued','certificateVerified','certificateRevoked','networkActivity'],true))$v=(bool)$v;if(substr((string)$k,-3)==='_at'&&is_string($v))$v=gmdate('Y-m-d\TH:i:s\Z',strtotime($v));$out[$key]=$v;}return$out;}
}
