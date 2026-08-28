<?php
declare(strict_types=1);
namespace Scvbt\Services;

use Scvbt\Exceptions\AuthorizationException;
use Scvbt\Exceptions\ConflictException;
use Scvbt\Exceptions\NotFoundException;
use Scvbt\Exceptions\ValidationException;
use Scvbt\Repositories\ProfileRepository;
use Scvbt\Validators\ProfileValidator;

final class ProfileService
{
    private ProfileRepository $repository;
    private ProfileValidator $validator;
    public function __construct(ProfileRepository $repository, ProfileValidator $validator) { $this->repository=$repository; $this->validator=$validator; }
    public function get(int $userId,string $role): array { $this->assertRole($role); return $this->mapProfile($this->repository->find($userId,$role) ?? throw new NotFoundException('Profile not found.')); }
    public function update(int $userId,string $role,array $input): array { $data=$this->validator->validateUpdate($input,$role);$this->repository->update($userId,$role,$data);return $this->get($userId,$role); }
    public function updateWallet(int $userId,string $role,array $input): array
    { $this->assertRole($role);$wallet=$this->validator->validateWallet($input);if(!$this->repository->updateWallet($userId,$role,$wallet) && $role==='UNIVERSITY') throw new ConflictException('An authorized University wallet cannot be changed without reauthorization.');return $this->get($userId,$role); }
    public function studentDashboard(int $userId,string $role): array { if($role!=='STUDENT')throw new AuthorizationException();return $this->mapRows($this->repository->studentDashboard($userId)); }
    public function studentActivity(int $userId,string $role,array $query): array { if($role!=='STUDENT')throw new AuthorizationException();[$page,$limit]=$this->pagination($query);$result=$this->repository->studentActivity($userId,$limit,($page-1)*$limit);return $this->page($this->mapRows($result['items']),$page,$limit,$result['total']); }
    public function search(int $userId,string $role,array $query): array
    {
        $this->assertRole($role);[$page,$limit]=$this->pagination($query);$q=trim((string)($query['q']??''));if(mb_strlen($q)>180)throw new ValidationException(['q'=>'Search query is too long.']);
        $status=isset($query['status'])?strtoupper(trim((string)$query['status'])):null;if($status==='' )$status=null;if($status!==null&&!in_array($status,['PENDING','CONFIRMED','REVOKED','FAILED'],true))throw new ValidationException(['status'=>'Invalid certificate status.']);
        $year=null;if(isset($query['year'])&&$query['year']!==''){$year=filter_var($query['year'],FILTER_VALIDATE_INT);if($year===false||$year<1900||$year>2200)throw new ValidationException(['year'=>'Enter a valid year.']);}
        $result=$this->repository->searchCertificates($userId,$role,['q'=>$q,'status'=>$status,'year'=>$year],$limit,($page-1)*$limit);return $this->page($this->mapRows($result['items']),$page,$limit,$result['total']);
    }
    private function assertRole(string $role): void { if(!in_array($role,['STUDENT','UNIVERSITY'],true))throw new AuthorizationException(); }
    private function pagination(array $q): array { $page=filter_var($q['page']??1,FILTER_VALIDATE_INT);$limit=filter_var($q['limit']??20,FILTER_VALIDATE_INT);if($page===false||$page<1)throw new ValidationException(['page'=>'Page must be at least 1.']);if($limit===false||$limit<1||$limit>100)throw new ValidationException(['limit'=>'Limit must be between 1 and 100.']);return[$page,$limit]; }
    private function page(array $items,int $page,int $limit,int $total): array{return['items'=>$items,'pagination'=>['page'=>$page,'limit'=>$limit,'total'=>$total,'totalPages'=>(int)ceil($total/$limit)]];}
    private function mapProfile(array $r): array { unset($r['id']);return $this->mapRows($r); }
    private function mapRows($value)
    {
        if(!is_array($value))return $value;
        $result=[];
        foreach($value as $key=>$item){
            $camel=is_string($key)?lcfirst(str_replace('_','',ucwords($key,'_'))):$key;
            if(is_string($key)&&substr($key,-3)==='_at'&&is_string($item))$item=gmdate('Y-m-d\TH:i:s\Z',strtotime($item));
            if($key==='blockchain_authorized')$item=(bool)$item;
            $result[$camel]=$this->mapRows($item);
        }
        return $result;
    }
}
