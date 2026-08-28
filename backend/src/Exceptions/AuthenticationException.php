<?php
declare(strict_types=1);
namespace Scvbt\Exceptions;
final class AuthenticationException extends ApiException { public function __construct(string $message = 'Authentication required.') { parent::__construct($message, 401); } }
