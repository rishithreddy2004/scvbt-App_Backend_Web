<?php
declare(strict_types=1);
namespace Scvbt\Http;

use Scvbt\Exceptions\NotFoundException;

final class Router
{
    private array $routes = [];
    public function add(string $method, string $path, array $handler, array $middleware = []): void { $this->routes[] = new Route($method, $path, $handler, $middleware); }
    public function get(string $path, array $handler, array $middleware = []): void { $this->add('GET', $path, $handler, $middleware); }
    public function post(string $path, array $handler, array $middleware = []): void { $this->add('POST', $path, $handler, $middleware); }
    public function patch(string $path, array $handler, array $middleware = []): void { $this->add('PATCH', $path, $handler, $middleware); }
    public function put(string $path, array $handler, array $middleware = []): void { $this->add('PUT', $path, $handler, $middleware); }
    public function dispatch(Request $request, callable $resolver): mixed
    {
        foreach ($this->routes as $route) {
            if ($route->method !== $request->method) continue;
            $regex = '#^' . preg_replace('/\{([A-Za-z][A-Za-z0-9_]*)\}/', '(?P<$1>[^/]+)', $route->pattern) . '$#';
            if (!preg_match($regex, $request->path, $matches)) continue;
            foreach ($matches as $key => $value) if (is_string($key)) $request->attributes[$key] = rawurldecode($value);
            $core = fn(Request $r) => $resolver($route->handler)($r);
            $pipeline = array_reduce(array_reverse($route->middleware), fn($next, $middleware) => fn(Request $r) => $resolver($middleware)->handle($r, $next), $core);
            return $pipeline($request);
        }
        throw new NotFoundException('API endpoint not found.');
    }
}
