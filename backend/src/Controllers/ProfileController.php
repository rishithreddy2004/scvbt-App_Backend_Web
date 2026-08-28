<?php
declare(strict_types=1);
namespace Scvbt\Controllers;

use Scvbt\Exceptions\AuthenticationException;
use Scvbt\Http\Request;
use Scvbt\Http\Response;
use Scvbt\Services\ProfileService;
use Scvbt\Services\WalletService;

final class ProfileController
{
    private ProfileService $service; private WalletService $wallets;
    public function __construct(ProfileService $service, WalletService $wallets) { $this->service=$service; $this->wallets=$wallets; }
    public function show(Request $request): void { [$id,$role]=$this->identity($request);Response::success($this->service->get($id,$role),'Profile retrieved.'); }
    public function update(Request $request): void { [$id,$role]=$this->identity($request);Response::success($this->service->update($id,$role,$request->body),'Profile updated successfully.'); }
    public function wallet(Request $request): void { [$id,$role]=$this->identity($request);Response::success($this->wallets->generate($id,$role),'Wallet address assigned.'); }
    private function identity(Request $request): array
    {
        $user=$request->attributes['user']??null;$id=$request->attributes['userId']??(is_array($user)?($user['id']??null):null);$role=$request->attributes['role']??(is_array($user)?($user['role']??null):null);
        if(!is_int($id)&&!(is_string($id)&&ctype_digit($id)))throw new AuthenticationException();
        if(!is_string($role))throw new AuthenticationException();return[(int)$id,strtoupper($role)];
    }
}
