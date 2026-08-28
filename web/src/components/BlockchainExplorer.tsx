import React, { useEffect, useState } from 'react';
import { Cpu, Box, Flame, Shield, Layers, RefreshCw, Terminal, Copy, Check } from 'lucide-react';
import { api, type NetworkStatus, type GasEstimate, type BlockInfo } from '../services/api';

export const BlockchainExplorer: React.FC = () => {
  const [network, setNetwork] = useState<NetworkStatus | null>(null);
  const [gas, setGas] = useState<GasEstimate | null>(null);
  const [blocks, setBlocks] = useState<BlockInfo[]>([]);
  const [contract, setContract] = useState<any>(null);
  const [loading, setLoading] = useState(true);
  const [copied, setCopied] = useState(false);

  const fetchBlockchainData = async () => {
    setLoading(true);
    try {
      const [netRes, gasRes, blocksRes, contractRes] = await Promise.all([
        api.getNetwork(),
        api.getGas(),
        api.getBlocks(),
        api.getContract(),
      ]);

      if (netRes.success && netRes.data) setNetwork(netRes.data);
      if (gasRes.success && gasRes.data) setGas(gasRes.data);
      if (blocksRes.success && blocksRes.data) setBlocks(blocksRes.data);
      if (contractRes.success && contractRes.data) setContract(contractRes.data);
    } catch (err) {
      console.error('Failed to load blockchain data', err);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchBlockchainData();
    const interval = setInterval(fetchBlockchainData, 15000);
    return () => clearInterval(interval);
  }, []);

  const copyContract = (addr: string) => {
    navigator.clipboard.writeText(addr);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  return (
    <div className="max-w-6xl mx-auto px-4 py-8 space-y-8">
      {/* Explorer Header */}
      <div className="flex flex-wrap items-center justify-between gap-4 border-b border-slate-800 pb-6">
        <div>
          <div className="flex items-center gap-2 text-cyan-400 text-xs font-mono mb-1">
            <Cpu className="w-4 h-4" />
            <span>HARDHAT LOCAL RPC TELEMETRY</span>
          </div>
          <h1 className="text-3xl font-extrabold text-white tracking-tight">
            Ethereum Blockchain Explorer
          </h1>
          <p className="text-slate-400 text-sm mt-1">
            Real-time ledger status, contract addresses, gas estimates, and verified blocks.
          </p>
        </div>

        <button
          onClick={fetchBlockchainData}
          disabled={loading}
          className="px-4 py-2 rounded-xl bg-slate-900 border border-slate-800 hover:border-cyan-500/50 text-slate-300 text-xs font-semibold flex items-center gap-2 transition-all"
        >
          <RefreshCw className={`w-3.5 h-3.5 text-cyan-400 ${loading ? 'animate-spin' : ''}`} />
          <span>Refresh Ledger</span>
        </button>
      </div>

      {/* Metrics Row */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {/* Network Metric */}
        <div className="glass-panel p-5 rounded-2xl border border-slate-800 space-y-2">
          <div className="flex items-center justify-between text-slate-400 text-xs font-medium">
            <span>Chain ID</span>
            <Layers className="w-4 h-4 text-blue-400" />
          </div>
          <p className="text-2xl font-black text-white font-mono">{network?.chainId || 31337}</p>
          <p className="text-xs text-slate-400 font-medium">{network?.networkName || 'Hardhat Local'}</p>
        </div>

        {/* Gas Metric */}
        <div className="glass-panel p-5 rounded-2xl border border-slate-800 space-y-2">
          <div className="flex items-center justify-between text-slate-400 text-xs font-medium">
            <span>Gas Price</span>
            <Flame className="w-4 h-4 text-amber-400" />
          </div>
          <p className="text-2xl font-black text-amber-400 font-mono">
            {gas?.gasPriceGwei || '0.00'} <span className="text-xs text-slate-400 font-normal">Gwei</span>
          </p>
          <p className="text-xs text-slate-400 font-medium">Est. Cost: {gas?.estimatedCostEth || '0.000000'} ETH</p>
        </div>

        {/* Confirmations Metric */}
        <div className="glass-panel p-5 rounded-2xl border border-slate-800 space-y-2">
          <div className="flex items-center justify-between text-slate-400 text-xs font-medium">
            <span>Confirmations</span>
            <Shield className="w-4 h-4 text-emerald-400" />
          </div>
          <p className="text-2xl font-black text-emerald-400 font-mono">
            {network?.confirmationsRequired || 3} <span className="text-xs text-slate-400 font-normal">Blocks</span>
          </p>
          <p className="text-xs text-slate-400 font-medium">Receipt Verification Rule</p>
        </div>

        {/* Block Height Metric */}
        <div className="glass-panel p-5 rounded-2xl border border-slate-800 space-y-2">
          <div className="flex items-center justify-between text-slate-400 text-xs font-medium">
            <span>Recent Blocks</span>
            <Box className="w-4 h-4 text-cyan-400" />
          </div>
          <p className="text-2xl font-black text-cyan-400 font-mono">{blocks.length || 0}</p>
          <p className="text-xs text-slate-400 font-medium">Mined on RPC Node</p>
        </div>
      </div>

      {/* Smart Contract Inspector Card */}
      <div className="glass-panel p-6 rounded-2xl border border-slate-800 space-y-4">
        <div className="flex items-center justify-between border-b border-slate-800/80 pb-4">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-cyan-950/80 border border-cyan-800/60 flex items-center justify-center text-cyan-400">
              <Terminal className="w-5 h-5" />
            </div>
            <div>
              <h3 className="text-base font-bold text-white">SCVBTCertificateRegistry.sol</h3>
              <p className="text-xs text-slate-400 font-mono">Solidity 0.8.20 • Ethereum EVM Contract</p>
            </div>
          </div>

          <button
            onClick={() => copyContract(contract?.contractAddress || '0x5FbDB2315678afecb367f032d93f642f64180aa3')}
            className="px-3 py-1.5 rounded-lg bg-slate-900 border border-slate-800 text-xs font-mono text-cyan-400 hover:text-cyan-300 flex items-center gap-1.5 transition-colors"
          >
            {copied ? <Check className="w-3.5 h-3.5 text-emerald-400" /> : <Copy className="w-3.5 h-3.5" />}
            <span>{copied ? 'Copied' : 'Copy Contract'}</span>
          </button>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4 text-xs font-mono">
          <div className="p-3.5 rounded-xl bg-slate-950 border border-slate-800">
            <span className="text-slate-500 block mb-1">Contract Address</span>
            <span className="text-cyan-300 break-all">
              {contract?.contractAddress || '0x5FbDB2315678afecb367f032d93f642f64180aa3'}
            </span>
          </div>

          <div className="p-3.5 rounded-xl bg-slate-950 border border-slate-800">
            <span className="text-slate-500 block mb-1">RPC Endpoint</span>
            <span className="text-emerald-400 break-all">
              {network?.rpcUrl || 'http://hardhat:8545'}
            </span>
          </div>
        </div>
      </div>

      {/* Blocks Table */}
      <div className="glass-panel rounded-2xl border border-slate-800 p-6 space-y-4">
        <h3 className="text-lg font-bold text-white flex items-center gap-2">
          <Box className="w-5 h-5 text-cyan-400" />
          <span>Latest Mined Blocks</span>
        </h3>

        {blocks.length === 0 ? (
          <div className="text-center py-12 text-slate-500 text-sm font-mono">
            No blocks retrieved yet or RPC starting...
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs font-mono">
              <thead>
                <tr className="text-slate-400 border-b border-slate-800">
                  <th className="py-3 px-4 font-semibold">Block #</th>
                  <th className="py-3 px-4 font-semibold">Hash</th>
                  <th className="py-3 px-4 font-semibold">Timestamp</th>
                  <th className="py-3 px-4 font-semibold">Txs</th>
                  <th className="py-3 px-4 font-semibold">Gas Used</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-800/60">
                {blocks.map((blk) => (
                  <tr key={blk.number} className="hover:bg-slate-900/50 transition-colors">
                    <td className="py-3 px-4 text-cyan-400 font-bold">#{blk.number}</td>
                    <td className="py-3 px-4 text-slate-300 break-all">{blk.hash.substring(0, 20)}...</td>
                    <td className="py-3 px-4 text-slate-400">{new Date(blk.timestamp * 1000).toLocaleString()}</td>
                    <td className="py-3 px-4 text-emerald-400 font-bold">{blk.transactionsCount}</td>
                    <td className="py-3 px-4 text-slate-400">{blk.gasUsed}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
};
