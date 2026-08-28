<?php
declare(strict_types=1);
namespace Scvbt\Exceptions;
final class NotFoundException extends ApiException { public function __construct(string $message = 'Resource not found.') { parent::__construct($message, 404); } }
