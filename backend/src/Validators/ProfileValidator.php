<?php
declare(strict_types=1);

namespace Scvbt\Validators;

use Scvbt\Exceptions\ValidationException;

final class ProfileValidator
{
    private const WALLET_PATTERN = '/^0x[a-fA-F0-9]{40}$/';
    private const FORBIDDEN_KEYS = ['role', 'email', 'password', 'privateKey', 'seedPhrase', 'mnemonic', 'blockchainAuthorized', 'authorizationTxHash'];

    public function validateUpdate(array $input, string $role): array
    {
        foreach (self::FORBIDDEN_KEYS as $key) {
            if (array_key_exists($key, $input)) {
                throw new ValidationException([$key => 'This field cannot be changed through the profile API.']);
            }
        }

        $allowed = $role === 'STUDENT'
            ? ['fullName', 'rollNumber', 'degree', 'batchStartYear', 'batchEndYear']
            : ['fullName', 'name', 'location', 'contactEmail'];
        $data = array_intersect_key($input, array_flip($allowed));
        $errors = [];

        foreach (['fullName', 'name'] as $field) {
            if (array_key_exists($field, $data)) {
                $data[$field] = trim((string) $data[$field]);
                if ($data[$field] === '' || mb_strlen($data[$field]) > 180) $errors[$field] = 'Enter a valid name.';
            }
        }
        foreach (['rollNumber' => 64, 'degree' => 180, 'location' => 180] as $field => $max) {
            if (array_key_exists($field, $data)) {
                $data[$field] = $this->nullableText($data[$field]);
                if ($data[$field] !== null && mb_strlen($data[$field]) > $max) $errors[$field] = "Must not exceed {$max} characters.";
            }
        }
        if (array_key_exists('contactEmail', $data)) {
            $data['contactEmail'] = $this->nullableText($data['contactEmail']);
            if ($data['contactEmail'] !== null) {
                $data['contactEmail'] = mb_strtolower($data['contactEmail']);
                if (!filter_var($data['contactEmail'], FILTER_VALIDATE_EMAIL) || strlen($data['contactEmail']) > 254) $errors['contactEmail'] = 'Enter a valid email address.';
            }
        }
        foreach (['batchStartYear', 'batchEndYear'] as $field) {
            if (array_key_exists($field, $data)) {
                $value = filter_var($data[$field], FILTER_VALIDATE_INT);
                if ($value === false || $value < 1900 || $value > 2200) $errors[$field] = 'Enter a valid year.';
                else $data[$field] = $value;
            }
        }
        if (isset($data['batchStartYear'], $data['batchEndYear']) && $data['batchEndYear'] < $data['batchStartYear']) {
            $errors['batchEndYear'] = 'Batch end year must not be before the start year.';
        }
        if ($data === [] && $errors === []) $errors['profile'] = 'Provide at least one editable field.';
        if ($errors !== []) throw new ValidationException($errors);
        return $data;
    }

    public function validateWallet(array $input): string
    {
        foreach (['privateKey', 'seedPhrase', 'mnemonic'] as $key) {
            if (array_key_exists($key, $input)) throw new ValidationException([$key => 'Wallet secrets must never be sent to SCVBT.']);
        }
        $wallet = trim((string) ($input['walletAddress'] ?? ''));
        if (!preg_match(self::WALLET_PATTERN, $wallet)) throw new ValidationException(['walletAddress' => 'Enter a valid Ethereum wallet address.']);
        return strtolower($wallet);
    }

    private function nullableText(mixed $value): ?string
    {
        $text = trim((string) $value);
        return $text === '' ? null : $text;
    }
}
