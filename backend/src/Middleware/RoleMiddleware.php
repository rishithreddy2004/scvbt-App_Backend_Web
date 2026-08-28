<?php
declare(strict_types=1);
namespace Scvbt\Middleware;

use Scvbt\Exceptions\AuthorizationException;
use Scvbt\Http\Request;

final class RoleMiddleware
{
    private string $role;
    public function __construct(string $role) { if (!in_array($role, ['STUDENT', 'UNIVERSITY'], true)) throw new \InvalidArgumentException('Unsupported application role.'); $this->role = $role; }
    public function handle(Request $request, callable $next)
    { $user = $request->attributes['user'] ?? null; if (!is_array($user) || ($user['role'] ?? null) !== $this->role) throw new AuthorizationException(); return $next($request); }
}
