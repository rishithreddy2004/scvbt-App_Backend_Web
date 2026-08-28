const { ethers } = require("hardhat");
const fs = require("fs");

async function main() {
  const [deployer] = await ethers.getSigners();
  const Registry = await ethers.getContractFactory("SCVBTCertificateRegistry");
  const registry = await Registry.deploy();
  await registry.waitForDeployment();

  const address     = await registry.getAddress();
  const issueTopic  = ethers.id("CertificateIssued(bytes32,address)");
  const revokeTopic = ethers.id("CertificateRevoked(bytes32)");

  console.log("SCVBTCertificateRegistry deployed to:", address);
  console.log("Deployer / backend sender:", deployer.address);
  console.log("Issue event topic:",  issueTopic);
  console.log("Revoke event topic:", revokeTopic);

  // Write a file that the api container reads via --env-file at startup.
  const env = [
    `CONTRACT_ADDRESS=${address}`,
    `BLOCKCHAIN_SENDER_ADDRESS=${deployer.address}`,
    `CONTRACT_ISSUE_EVENT_TOPIC=${issueTopic}`,
    `CONTRACT_REVOKE_EVENT_TOPIC=${revokeTopic}`,
  ].join("\n") + "\n";

  fs.writeFileSync("/blockchain/deployed.env", env);
  console.log("Wrote /blockchain/deployed.env");
}

main().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});
