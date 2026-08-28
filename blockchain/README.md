# SCVBT Hardhat Blockchain

This workspace provides the real local Ethereum-compatible SCVBT certificate registry used by the PHP backend in development.

## Run Locally

```bash
cd blockchain
npm install
npm run compile
npm test
npm run node
```

In another terminal:

```bash
cd blockchain
npm run deploy:localhost
```

Copy the printed values into `backend/.env`:

```env
BLOCKCHAIN_RPC_URL=http://host.docker.internal:8545
BLOCKCHAIN_NETWORK_NAME=Hardhat Local
BLOCKCHAIN_CHAIN_ID=31337
BLOCKCHAIN_SENDER_ADDRESS=<deployer address>
CONTRACT_ADDRESS=<deployed contract address>
CONTRACT_ISSUE_EVENT_TOPIC=<printed issue topic>
CONTRACT_REVOKE_EVENT_TOPIC=<printed revoke topic>
```

If the backend runs directly on the host instead of Docker, use `http://127.0.0.1:8545`.

The contract stores certificate hashes and revocation state only. Full certificate records remain in MySQL.
