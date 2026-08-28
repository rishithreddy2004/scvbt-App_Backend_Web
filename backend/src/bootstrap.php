<?php
declare(strict_types=1);

use Scvbt\Container;
use Scvbt\Mail\MailServiceInterface;
use Scvbt\Mail\PhpMailerService;
use Scvbt\Middleware\RoleMiddleware;

/** @var Container $container */
$container->set(MailServiceInterface::class, fn(Container $c) => new PhpMailerService($c->get(Scvbt\Logging\Logger::class)));
$container->set('role.student', fn() => new RoleMiddleware('STUDENT'));
$container->set('role.university', fn() => new RoleMiddleware('UNIVERSITY'));
