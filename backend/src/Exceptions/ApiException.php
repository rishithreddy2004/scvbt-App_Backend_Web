<?php
declare(strict_types=1);
namespace Scvbt\Exceptions;

class ApiException extends \RuntimeException
{
    public int $status;
    public array $errors;
    public function __construct(string $message, int $status = 400, array $errors = []) { parent::__construct($message); $this->status = $status; $this->errors = $errors; }
}
