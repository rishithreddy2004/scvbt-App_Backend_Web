<?php
declare(strict_types=1);

namespace Scvbt\Services;

use kornrunner\Keccak;
use Scvbt\Config\Env;
use Scvbt\Exceptions\ServiceUnavailableException;
use Scvbt\Repositories\ProfileRepository;

/**
 * Manages wallet address assignment for SCVBT accounts.
 *
 * Hardhat context:
 *   The RPC blockchain service uses `eth_sendTransaction` with `from = BLOCKCHAIN_SENDER_ADDRESS`,
 *   which is one of Hardhat's 20 pre-funded, unlocked accounts. Only those accounts can send
 *   transactions — a randomly generated wallet would have zero ETH and fail.
 *
 * Therefore:
 *   - UNIVERSITY: assigned BLOCKCHAIN_SENDER_ADDRESS directly (the funded Hardhat account).
 *     Their wallet_address IS the address that signs certificate transactions on-chain.
 *   - STUDENT: a real secp256k1 address is generated and stored. It is informational only
 *     (students never sign blockchain transactions in this architecture).
 *
 * The endpoint is idempotent — calling it again returns the existing address.
 */
final class WalletService
{
    private ProfileRepository $profiles;

    public function __construct(ProfileRepository $profiles)
    {
        $this->profiles = $profiles;
    }

    /**
     * Assigns or returns the wallet address for the given user.
     * Returns ['walletAddress' => '0x...', 'generated' => bool]
     */
    public function generate(int $userId, string $role): array
    {
        $existing = $this->profiles->getWalletAddress($userId, $role);
        if ($existing !== null) {
            return ['walletAddress' => $existing, 'generated' => false];
        }

        if ($role === 'UNIVERSITY') {
            // Universities use the configured Hardhat sender — it is already funded and unlocked.
            $address = strtolower(Env::string('BLOCKCHAIN_SENDER_ADDRESS'));
            if (!preg_match('/^0x[a-f0-9]{40}$/', $address)) {
                throw new ServiceUnavailableException(
                    'BLOCKCHAIN_SENDER_ADDRESS is not configured. Run the Hardhat deployer first.'
                );
            }
            $this->profiles->storeWallet($userId, $role, $address, null);
            return ['walletAddress' => $address, 'generated' => true];
        }

        // Students: generate a real random Ethereum address (informational, never signs txns).
        [, $address] = $this->generateKeypair();
        $this->profiles->storeWallet($userId, $role, $address, null);
        return ['walletAddress' => $address, 'generated' => true];
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    /**
     * Generates a secp256k1 keypair and derives the checksummed Ethereum address.
     * Uses PHP's openssl extension with the secp256k1 named curve.
     *
     * @return array{string, string}  [privateKeyHex, checksummed '0x...' address]
     */
    private function generateKeypair(): array
    {
        $key = openssl_pkey_new([
            'curve_name'       => 'secp256k1',
            'private_key_type' => OPENSSL_KEYTYPE_EC,
        ]);
        if ($key === false) {
            throw new ServiceUnavailableException('Unable to generate Ethereum keypair.');
        }

        $details = openssl_pkey_get_details($key);
        if ($details === false || !isset($details['ec']['d'], $details['ec']['x'], $details['ec']['y'])) {
            throw new ServiceUnavailableException('Unable to extract keypair components.');
        }

        // Build the uncompressed public key: 0x04 || x (32 bytes) || y (32 bytes)
        $x = str_pad(bin2hex($details['ec']['x']), 64, '0', STR_PAD_LEFT);
        $y = str_pad(bin2hex($details['ec']['y']), 64, '0', STR_PAD_LEFT);
        $publicKeyHex = '04' . $x . $y;

        return [bin2hex($details['ec']['d']), $this->deriveAddress($publicKeyHex)];
    }

    /**
     * Derives an EIP-55 checksummed Ethereum address from an uncompressed public key hex string.
     */
    private function deriveAddress(string $publicKeyHex): string
    {
        // Strip the 0x04 prefix before hashing
        $pubKeyBytes = hex2bin(substr($publicKeyHex, 2));
        $hash = Keccak::hash($pubKeyBytes, 256); // 64 hex chars = 32 bytes
        $addressHex = substr($hash, -40);         // last 20 bytes
        return $this->toChecksumAddress($addressHex);
    }

    /**
     * Applies EIP-55 mixed-case checksum to a raw 40-hex-char address.
     */
    private function toChecksumAddress(string $addressHex): string
    {
        $addressLower = strtolower($addressHex);
        $hash = Keccak::hash($addressLower, 256);
        $result = '0x';
        for ($i = 0; $i < 40; $i++) {
            $result .= hexdec($hash[$i]) >= 8
                ? strtoupper($addressLower[$i])
                : $addressLower[$i];
        }
        return $result;
    }
}
