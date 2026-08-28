<?php
declare(strict_types=1);
namespace Scvbt\Blockchain;

interface BlockchainService
{
    public function getNetworkStatus(): array;
    public function getLatestBlock(): int;
    public function getBlock(int $number): array;
    public function getTransactionReceipt(string $transactionHash): ?array;
    public function recordCertificate(string $certificateHash, string $issuer): array;
    public function recordRevocation(string $certificateHash): array;
    public function verifyCertificateTransaction(string $transactionHash, string $expectedHash, string $expectedIssuer): array;
    public function verifyRevocationTransaction(string $transactionHash, string $certificateHash): array;
    public function getGasPrice(): array;
    public function getContractInfo(): array;
}
