<?php
declare(strict_types=1);
namespace Scvbt\Blockchain;

use Scvbt\Config\Env;
use Scvbt\Exceptions\ServiceUnavailableException;
use kornrunner\Keccak;

final class RpcBlockchainService implements BlockchainService
{
    private string $rpcUrl;
    private string $contract;
    private int $chainId;
    private string $network;
    private string $issueTopic;
    private string $revokeTopic;
    private string $sender;

    public function __construct()
    {
        $this->rpcUrl = Env::string('BLOCKCHAIN_RPC_URL');
        $this->contract = strtolower(Env::string('CONTRACT_ADDRESS'));
        $this->chainId = Env::int('BLOCKCHAIN_CHAIN_ID', 80002);
        $this->network = Env::string('BLOCKCHAIN_NETWORK_NAME', 'Polygon Amoy');
        $this->issueTopic = strtolower(Env::string('CONTRACT_ISSUE_EVENT_TOPIC', '0x' . Keccak::hash('CertificateIssued(bytes32,address)', 256)));
        $this->revokeTopic = strtolower(Env::string('CONTRACT_REVOKE_EVENT_TOPIC', '0x' . Keccak::hash('CertificateRevoked(bytes32)', 256)));
        $this->sender = strtolower(Env::string('BLOCKCHAIN_SENDER_ADDRESS'));
    }

    public function getNetworkStatus(): array { return ['network' => $this->network, 'chainId' => $this->chainId, 'status' => 'OPERATIONAL', 'latestBlock' => $this->getLatestBlock(), 'gasPriceGwei' => $this->getGasPrice()['gasPriceGwei'], 'contractAddress' => $this->contract]; }
    public function getLatestBlock(): int { return self::hexToInt($this->rpc('eth_blockNumber')); }
    public function getBlock(int $number): array { $block = $this->rpc('eth_getBlockByNumber', ['0x' . dechex($number), true]); if (!is_array($block)) throw new ServiceUnavailableException('Block was not found.'); $transactions=[];foreach($block['transactions']??[] as $transaction){if(is_array($transaction)&&strtolower((string)($transaction['to']??''))===$this->contract)$transactions[]=['transactionHash'=>strtolower((string)$transaction['hash']),'from'=>strtolower((string)$transaction['from']),'to'=>$this->contract];}return ['blockNumber' => self::hexToInt($block['number']), 'timestamp' => gmdate('c', self::hexToInt($block['timestamp'])), 'transactions' => $transactions, 'credentialTransactionCount' => count($transactions)]; }
    public function getTransactionReceipt(string $transactionHash): ?array { $receipt = $this->rpc('eth_getTransactionReceipt', [$transactionHash]); if ($receipt === null) return null; $latest = $this->getLatestBlock(); $block = self::hexToInt($receipt['blockNumber']); return ['transactionHash' => strtolower($transactionHash), 'status' => self::hexToInt($receipt['status']) === 1, 'blockNumber' => $block, 'confirmations' => max(0, $latest - $block + 1), 'contractAddress' => strtolower((string) ($receipt['to'] ?? '')), 'logs' => $receipt['logs'] ?? []]; }
    public function recordCertificate(string $certificateHash, string $issuer): array { $tx = $this->send('issueCertificate(bytes32,address)', [$this->bytes32($certificateHash), $this->address($issuer)]); return $this->verifyCertificateTransaction($tx, $certificateHash, $issuer); }
    public function recordRevocation(string $certificateHash): array { $tx = $this->send('revokeCertificate(bytes32)', [$this->bytes32($certificateHash)]); return $this->verifyRevocationTransaction($tx, $certificateHash); }
    public function verifyCertificateTransaction(string $transactionHash, string $expectedHash, string $expectedIssuer): array { return $this->verifyEvent($transactionHash, $this->issueTopic, $expectedHash, $expectedIssuer); }
    public function verifyRevocationTransaction(string $transactionHash, string $certificateHash): array { return $this->verifyEvent($transactionHash, $this->revokeTopic, $certificateHash, null); }
    public function getGasPrice(): array { $wei = self::hexToInt($this->rpc('eth_gasPrice')); return ['gasPriceGwei' => round($wei / 1_000_000_000, 3), 'estimateAvailable' => false]; }
    public function getContractInfo(): array { return ['address' => $this->contract, 'network' => $this->network, 'chainId' => $this->chainId, 'version' => Env::string('CONTRACT_VERSION', 'unknown'), 'capabilities' => ['ISSUE', 'REVOKE', 'VERIFY']]; }

    private function verifyEvent(string $transactionHash, string $topic, string $certificateHash, ?string $issuer): array
    {
        if (self::hexToInt($this->rpc('eth_chainId')) !== $this->chainId) throw new ServiceUnavailableException('Blockchain RPC chain does not match configured chain ID.');
        $receipt = $this->getTransactionReceipt($transactionHash);
        if ($receipt === null) throw new ServiceUnavailableException('Blockchain receipt is not available yet.');
        if (!$receipt['status'] || $receipt['contractAddress'] !== $this->contract) throw new ServiceUnavailableException('Transaction did not succeed on the configured contract.');
        $needle = strtolower(substr($certificateHash, 2));
        foreach ($receipt['logs'] as $log) {
            if (strtolower((string) ($log['address'] ?? '')) !== $this->contract) continue;
            $topics = array_map('strtolower', $log['topics'] ?? []);
            $encoded = implode('', $topics) . strtolower((string) ($log['data'] ?? ''));
            if (($topics[0] ?? '') === $topic && strpos($encoded, $needle) !== false && ($issuer === null || strpos($encoded, strtolower(substr($issuer, 2))) !== false)) return $receipt;
        }
        throw new ServiceUnavailableException('Required contract event did not match the certificate.');
    }

    private function rpc(string $method, array $params = [])
    {
        $payload = json_encode(['jsonrpc' => '2.0', 'id' => random_int(1, PHP_INT_MAX), 'method' => $method, 'params' => $params], JSON_THROW_ON_ERROR);
        $context = stream_context_create(['http' => ['method' => 'POST', 'header' => "Content-Type: application/json\r\n", 'content' => $payload, 'timeout' => 10, 'ignore_errors' => true]]);
        $raw = @file_get_contents($this->rpcUrl, false, $context);
        if ($raw === false) throw new ServiceUnavailableException('Blockchain RPC is unavailable.');
        $decoded = json_decode($raw, true, 512, JSON_THROW_ON_ERROR);
        if (isset($decoded['error'])) throw new ServiceUnavailableException('Blockchain RPC rejected the request.');
        return $decoded['result'] ?? null;
    }
    private function send(string $signature, array $encodedArgs): string
    {
        if (!preg_match('/^0x[a-f0-9]{40}$/', $this->sender)) throw new ServiceUnavailableException('Blockchain sender address is not configured.');
        $data = '0x' . substr(Keccak::hash($signature, 256), 0, 8) . implode('', $encodedArgs);
        $hash = $this->rpc('eth_sendTransaction', [['from' => $this->sender, 'to' => $this->contract, 'data' => $data]]);
        if (!is_string($hash) || !preg_match('/^0x[a-fA-F0-9]{64}$/', $hash)) throw new ServiceUnavailableException('Blockchain transaction was not accepted.');
        return strtolower($hash);
    }
    private function bytes32(string $value): string
    {
        if (!preg_match('/^0x[a-fA-F0-9]{64}$/', $value)) throw new ServiceUnavailableException('Invalid certificate hash for blockchain transaction.');
        return strtolower(substr($value, 2));
    }
    private function address(string $value): string
    {
        if (!preg_match('/^0x[a-fA-F0-9]{40}$/', $value)) throw new ServiceUnavailableException('Invalid issuer wallet for blockchain transaction.');
        return str_pad(strtolower(substr($value, 2)), 64, '0', STR_PAD_LEFT);
    }
    private static function hexToInt($value): int { return is_int($value) ? $value : (int) hexdec((string) $value); }
}
