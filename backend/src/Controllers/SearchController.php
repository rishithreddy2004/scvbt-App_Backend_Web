<?php
declare(strict_types=1);
namespace Scvbt\Controllers;

use Scvbt\Exceptions\AuthenticationException;
use Scvbt\Http\Request;
use Scvbt\Http\Response;
use Scvbt\Services\ProfileService;

final class SearchController
{
    private ProfileService $service;
    public function __construct(ProfileService $service) { $this->service=$service; }
    public function certificates(Request $request): void
    {
        $u=$request->attributes['user']??null;$id=$request->attributes['userId']??(is_array($u)?($u['id']??null):null);$role=$request->attributes['role']??(is_array($u)?($u['role']??null):null);
        if((!is_int($id)&&!(is_string($id)&&ctype_digit($id)))||!is_string($role))throw new AuthenticationException();
        Response::success($this->service->search((int)$id,strtoupper($role),$request->query),'Certificate search completed.');
    }
}
