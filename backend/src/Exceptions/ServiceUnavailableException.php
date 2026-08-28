<?php
declare(strict_types=1);
namespace Scvbt\Exceptions;
final class ServiceUnavailableException extends ApiException { public function __construct(string $message = 'Service temporarily unavailable.') { parent::__construct($message, 503); } }
