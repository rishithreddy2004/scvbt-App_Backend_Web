<?php
declare(strict_types=1);
namespace Scvbt\Exceptions;
final class ConflictException extends ApiException { public function __construct(string $message) { parent::__construct($message, 409); } }
