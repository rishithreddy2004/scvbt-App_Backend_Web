<?php
declare(strict_types=1);
namespace Scvbt\Validators;

use Scvbt\Exceptions\ValidationException;

final class CertificateValidator
{
    public function issuance(array $input): array
    {
        $errors = [];
        $values = [];
        foreach (['studentName' => 120, 'rollNumber' => 64, 'degree' => 180, 'grade' => 100, 'certificateType' => 50] as $field => $max) {
            $value = trim((string) ($input[$field] ?? ''));
            if ($value === '' || mb_strlen($value) > $max) $errors[$field] = "Enter a valid {$field}.";
            $values[$field] = preg_replace('/\s+/u', ' ', $value) ?? $value;
        }
        $values['programme'] = trim((string) ($input['programme'] ?? '')) ?: null;
        $year = filter_var($input['passingYear'] ?? null, FILTER_VALIDATE_INT);
        if ($year === false || $year < 1900 || $year > ((int) gmdate('Y') + 1)) $errors['passingYear'] = 'Enter a valid passing year.';
        $values['passingYear'] = (int) $year;
        if ($errors !== []) throw new ValidationException($errors);
        return $values;
    }

    public function transactionHash(string $value): string
    {
        $value = strtolower(trim($value));
        if (!preg_match('/^0x[a-f0-9]{64}$/', $value)) throw new ValidationException(['transactionHash' => 'Enter a valid transaction hash.']);
        return $value;
    }

    public function certificateHash(string $value): string
    {
        $value = strtolower(trim($value));
        if (!preg_match('/^0x[a-f0-9]{64}$/', $value)) throw new ValidationException(['certificateHash' => 'Enter a valid certificate hash.']);
        return $value;
    }

    public function uuid(string $value): string
    {
        if (!preg_match('/^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i', $value)) throw new ValidationException(['id' => 'Enter a valid certificate identifier.']);
        return strtolower($value);
    }

    public function revocationReason(mixed $value): string
    {
        $reason = trim((string) $value);
        if (mb_strlen($reason) < 10 || mb_strlen($reason) > 500) throw new ValidationException(['reason' => 'Reason must be between 10 and 500 characters.']);
        return $reason;
    }
}
