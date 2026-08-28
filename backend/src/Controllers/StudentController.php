<?php
declare(strict_types=1);
namespace Scvbt\Controllers;

use Scvbt\Exceptions\AuthenticationException;
use Scvbt\Http\Request;
use Scvbt\Http\Response;
use Scvbt\Services\ProfileService;

final class StudentController
{
    private ProfileService $service;
    public function __construct(ProfileService $service) { $this->service=$service; }
    public function dashboard(Request $request): void { [$id,$role]=$this->identity($request);Response::success($this->service->studentDashboard($id,$role),'Student dashboard retrieved.'); }
    public function activity(Request $request): void { [$id,$role]=$this->identity($request);Response::success($this->service->studentActivity($id,$role,$request->query),'Student activity retrieved.'); }
    private function identity(Request $request): array { $u=$request->attributes['user']??null;$id=$request->attributes['userId']??(is_array($u)?($u['id']??null):null);$role=$request->attributes['role']??(is_array($u)?($u['role']??null):null);if((!is_int($id)&&!(is_string($id)&&ctype_digit($id)))||!is_string($role))throw new AuthenticationException();return[(int)$id,strtoupper($role)]; }
}
