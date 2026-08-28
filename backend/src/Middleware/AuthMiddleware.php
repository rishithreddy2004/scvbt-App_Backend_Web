<?php
declare(strict_types=1);
namespace Scvbt\Middleware;

use Scvbt\Exceptions\AuthenticationException;
use Scvbt\Http\Request;
use Scvbt\Repositories\UserRepository;
use Scvbt\Security\JwtService;

final class AuthMiddleware
{
    private JwtService $jwt; private UserRepository $users;
    public function __construct(JwtService $jwt, UserRepository $users) { $this->jwt = $jwt; $this->users = $users; }
    public function handle(Request $request, callable $next)
    {
        $header = $request->header('authorization');
        if ($header === null || !preg_match('/^Bearer\s+(.+)$/i', trim($header), $matches)) throw new AuthenticationException();
        $claims = $this->jwt->decode($matches[1]); $uuid = (string) ($claims['sub'] ?? ''); $user = $this->users->findByUuid($uuid);
        if ($user === null || $user['account_status'] !== 'ACTIVE' || $user['email_verified_at'] === null) throw new AuthenticationException('Account is not available.');
        if (($claims['role'] ?? null) !== $user['role']) throw new AuthenticationException('Access token is no longer valid.');
        $request->attributes['user'] = $user; $request->attributes['tokenClaims'] = $claims; return $next($request);
    }
}
