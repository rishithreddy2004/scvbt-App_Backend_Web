<?php
declare(strict_types=1);
namespace Scvbt\Http;

final class Request
{
    public array $attributes = [];
    public string $method;
    public string $path;
    public array $query;
    public array $body;
    public array $headers;
    public array $files;
    public string $ip;
    public function __construct(string $method, string $path, array $query, array $body, array $headers, array $files, string $ip) { $this->method = $method; $this->path = $path; $this->query = $query; $this->body = $body; $this->headers = $headers; $this->files = $files; $this->ip = $ip; }
    public static function capture(): self
    {
        $headers = function_exists('getallheaders') ? getallheaders() : [];
        $raw = file_get_contents('php://input') ?: '';
        $body = $raw !== '' ? json_decode($raw, true, 512, JSON_THROW_ON_ERROR) : $_POST;
        if (!is_array($body)) $body = [];
        $path = parse_url($_SERVER['REQUEST_URI'] ?? '/', PHP_URL_PATH) ?: '/';
        $normalized = [];
        foreach ($headers as $key => $value) $normalized[strtolower((string) $key)] = (string) $value;
        return new self(strtoupper($_SERVER['REQUEST_METHOD'] ?? 'GET'), rtrim($path, '/') ?: '/', $_GET, $body, $normalized, $_FILES, $_SERVER['REMOTE_ADDR'] ?? 'unknown');
    }
    public function header(string $name): ?string { return $this->headers[strtolower($name)] ?? null; }
    public function input(string $key, mixed $default = null): mixed { return $this->body[$key] ?? $default; }
}
