<?php
declare(strict_types=1);
namespace Scvbt\Exceptions;
final class AuthorizationException extends ApiException { public function __construct(string $message = 'You are not permitted to perform this action.') { parent::__construct($message, 403); } }
