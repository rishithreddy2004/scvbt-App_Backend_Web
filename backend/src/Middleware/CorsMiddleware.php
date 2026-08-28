<?php
declare(strict_types=1);
namespace Scvbt\Middleware;

use Scvbt\Config\Env;
use Scvbt\Exceptions\AuthorizationException;
use Scvbt\Http\Request;

final class CorsMiddleware
{
    public function handle(Request $request, callable $next): mixed
    {
        $origin = $request->header('origin');
        if ($origin !== null) {
            $allowedRaw = Env::string('ALLOWED_ORIGINS', '');
            $allowed = array_filter(array_map('trim', explode(',', $allowedRaw)));
            $isLocal = Env::string('APP_ENV', 'production') === 'local' || $allowedRaw === '' || in_array('*', $allowed, true);
            
            if (!$isLocal && !in_array($origin, $allowed, true)) {
                throw new AuthorizationException('Origin not allowed.');
            }
            
            header('Access-Control-Allow-Origin: ' . $origin);
            header('Access-Control-Allow-Credentials: true');
            header('Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS');
            header('Access-Control-Allow-Headers: Content-Type, Authorization, X-Requested-With, Accept');
            header('Vary: Origin');

            if ($request->method === 'OPTIONS') {
                http_response_code(204);
                exit;
            }
        }
        return $next($request);
    }
}
