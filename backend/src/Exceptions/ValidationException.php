<?php
declare(strict_types=1);
namespace Scvbt\Exceptions;
final class ValidationException extends ApiException { public function __construct(array $errors, string $message = 'Validation failed.') { parent::__construct($message, 422, $errors); } }
