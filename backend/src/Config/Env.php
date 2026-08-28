<?php
declare(strict_types=1);
namespace Scvbt\Config;

final class Env
{
    public static function string(string $key, ?string $default = null): string
    {
        $value = $_ENV[$key] ?? $_SERVER[$key] ?? getenv($key);
        if ($value === false || $value === null || $value === '') {
            if ($default !== null) return $default;
            throw new \RuntimeException("Missing environment variable: {$key}");
        }
        return (string) $value;
    }

    public static function int(string $key, int $default): int { return (int) self::string($key, (string) $default); }
    public static function bool(string $key, bool $default = false): bool { return filter_var(self::string($key, $default ? 'true' : 'false'), FILTER_VALIDATE_BOOL); }
}
