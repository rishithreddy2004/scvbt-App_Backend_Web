<?php
declare(strict_types=1);
namespace Scvbt\Controllers;

use Scvbt\Blockchain\BlockchainFactory;
use Scvbt\Exceptions\ValidationException;
use Scvbt\Http\Request;
use Scvbt\Http\Response;

final class BlockchainController
{
    private $service;
    public function __construct(BlockchainFactory $factory){$this->service=$factory->create();}
    public function network(Request $r): void { Response::success($this->service->getNetworkStatus(),'Network status retrieved.'); }
    public function blocks(Request $r): void { $limit=filter_var($r->query['limit']??20,FILTER_VALIDATE_INT,['options'=>['min_range'=>1,'max_range'=>100]]);if($limit===false)throw new ValidationException(['limit'=>'Limit must be between 1 and 100.']);$latest=$this->service->getLatestBlock();$items=[];for($i=0;$i<$limit&&$latest-$i>=0;$i++)$items[]=$this->service->getBlock($latest-$i);Response::success(['items'=>$items],'Relevant blocks retrieved.'); }
    public function block(Request $r): void { $number=filter_var($r->attributes['blockNumber']??null,FILTER_VALIDATE_INT,['options'=>['min_range'=>0]]);if($number===false)throw new ValidationException(['blockNumber'=>'Enter a valid block number.']);Response::success($this->service->getBlock((int)$number),'Block retrieved.'); }
    public function gasEstimate(Request $r): void { Response::success($this->service->getGasPrice(),'Network gas information retrieved.'); }
    public function contract(Request $r): void { Response::success($this->service->getContractInfo(),'Contract information retrieved.'); }
}
