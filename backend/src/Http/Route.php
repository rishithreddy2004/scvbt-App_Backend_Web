<?php
declare(strict_types=1);
namespace Scvbt\Http;
final class Route
{
    public string $method;
    public string $pattern;
    public array $handler;
    public array $middleware;
    public function __construct(string $method, string $pattern, array $handler, array $middleware = []) { $this->method = $method; $this->pattern = $pattern; $this->handler = $handler; $this->middleware = $middleware; }
}
