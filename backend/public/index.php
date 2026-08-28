<?php
declare(strict_types=1);

use Dotenv\Dotenv;
use Scvbt\Container;
use Scvbt\Exceptions\ApiException;
use Scvbt\Http\Request;
use Scvbt\Http\Response;
use Scvbt\Http\Router;
use Scvbt\Logging\Logger;

require dirname(__DIR__) . '/vendor/autoload.php';
$root = dirname(__DIR__);
if (is_file($root . '/.env')) Dotenv::createMutable($root)->safeLoad();
date_default_timezone_set($_ENV['APP_TIMEZONE'] ?? 'UTC');

$container = new Container();
$container->set(Logger::class, fn() => new Logger($root . '/storage/logs/app.log'));
if (is_file($root . '/src/bootstrap.php')) require $root . '/src/bootstrap.php';
$router = new Router();
require $root . '/routes/api.php';

try {
    $request = Request::capture();
    $router->dispatch($request, fn(array|string $definition) => is_array($definition)
        ? function(Request $request) use ($container, $definition) { return $container->get($definition[0])->{$definition[1]}($request); }
        : $container->get($definition));
} catch (\JsonException) {
    Response::error('Malformed JSON request.', 400);
} catch (ApiException $exception) {
    Response::error($exception->getMessage(), $exception->status, $exception->errors);
} catch (\Throwable $exception) {
    $container->get(Logger::class)->error('unhandled_exception', ['type' => $exception::class, 'message' => $exception->getMessage()]);
    Response::error('An unexpected error occurred.', 500);
}
