const { expect } = require("chai");
const { ethers } = require("hardhat");

describe("SCVBTCertificateRegistry", function () {
  async function deploy() {
    const [owner, issuer] = await ethers.getSigners();
    const Registry = await ethers.getContractFactory("SCVBTCertificateRegistry");
    const registry = await Registry.deploy();
    await registry.waitForDeployment();
    return { registry, owner, issuer };
  }

  it("records and verifies a certificate hash", async function () {
    const { registry, issuer } = await deploy();
    const hash = ethers.keccak256(ethers.toUtf8Bytes("scvbt:test:certificate"));
    await registry.setIssuer(issuer.address, true);

    await expect(registry.issueCertificate(hash, issuer.address))
      .to.emit(registry, "CertificateIssued")
      .withArgs(hash, issuer.address);

    const [valid, revoked, storedIssuer] = await registry.verifyCertificate(hash);
    expect(valid).to.equal(true);
    expect(revoked).to.equal(false);
    expect(storedIssuer).to.equal(issuer.address);
  });

  it("revokes an issued certificate hash", async function () {
    const { registry, issuer } = await deploy();
    const hash = ethers.keccak256(ethers.toUtf8Bytes("scvbt:test:revoked"));
    await registry.setIssuer(issuer.address, true);
    await registry.issueCertificate(hash, issuer.address);

    await expect(registry.revokeCertificate(hash))
      .to.emit(registry, "CertificateRevoked")
      .withArgs(hash);

    const [valid, revoked] = await registry.verifyCertificate(hash);
    expect(valid).to.equal(false);
    expect(revoked).to.equal(true);
  });
});
