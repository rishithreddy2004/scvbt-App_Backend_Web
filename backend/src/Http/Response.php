<?php
declare(strict_types=1);
namespace Scvbt\Http;

final class Response
{
    public static function success(mixed $data = null, string $message = 'Request completed successfully.', int $status = 200): void { self::json(['success' => true, 'message' => $message, 'data' => $data], $status); }
    public static function error(string $message, int $status, array $errors = []): void
    {
        $payload = ['success' => false, 'message' => $message];
        if ($errors !== []) $payload['errors'] = $errors;
        self::json($payload, $status);
    }
    public static function json(array $payload, int $status): void
    {
        http_response_code($status); header('Content-Type: application/json; charset=utf-8'); header('X-Content-Type-Options: nosniff'); header('Cache-Control: no-store');
        echo json_encode($payload, JSON_UNESCAPED_SLASHES | JSON_UNESCAPED_UNICODE | JSON_THROW_ON_ERROR); exit;
    }
    public static function download(string $content, string $contentType, string $fileName): void
    {
        http_response_code(200); header('Content-Type: ' . $contentType); header('Content-Disposition: attachment; filename="' . preg_replace('/[^A-Za-z0-9._-]/', '_', $fileName) . '"'); header('X-Content-Type-Options: nosniff'); echo $content; exit;
    }
}
