<?php
declare(strict_types=1);
namespace Scvbt\Blockchain;

use Scvbt\Config\Env;

final class BlockchainFactory
{
    public function create(): BlockchainService
    {
        return new RpcBlockchainService();
    }
}
