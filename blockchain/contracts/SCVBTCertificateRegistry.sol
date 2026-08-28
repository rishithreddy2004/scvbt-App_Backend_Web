// SPDX-License-Identifier: MIT
pragma solidity ^0.8.28;

contract SCVBTCertificateRegistry {
    address public owner;

    mapping(address => bool) public authorizedIssuers;
    mapping(bytes32 => CertificateRecord) private certificates;

    struct CertificateRecord {
        address issuer;
        uint256 issuedAt;
        uint256 revokedAt;
        bool exists;
        bool revoked;
    }

    event IssuerAuthorized(address indexed issuer, bool authorized);
    event CertificateIssued(bytes32 indexed certificateHash, address indexed issuer);
    event CertificateRevoked(bytes32 indexed certificateHash);

    modifier onlyOwner() {
        require(msg.sender == owner, "SCVBT: owner only");
        _;
    }

    constructor() {
        owner = msg.sender;
        authorizedIssuers[msg.sender] = true;
        emit IssuerAuthorized(msg.sender, true);
    }

    function setIssuer(address issuer, bool authorized) external onlyOwner {
        require(issuer != address(0), "SCVBT: zero issuer");
        authorizedIssuers[issuer] = authorized;
        emit IssuerAuthorized(issuer, authorized);
    }

    function issueCertificate(bytes32 certificateHash, address issuer) external {
        require(certificateHash != bytes32(0), "SCVBT: empty hash");
        require(issuer != address(0), "SCVBT: zero issuer");
        require(msg.sender == owner || authorizedIssuers[msg.sender], "SCVBT: sender not authorized");
        require(authorizedIssuers[issuer] || msg.sender == owner, "SCVBT: issuer not authorized");
        require(!certificates[certificateHash].exists, "SCVBT: already issued");

        certificates[certificateHash] = CertificateRecord({
            issuer: issuer,
            issuedAt: block.timestamp,
            revokedAt: 0,
            exists: true,
            revoked: false
        });

        emit CertificateIssued(certificateHash, issuer);
    }

    function revokeCertificate(bytes32 certificateHash) external {
        CertificateRecord storage record = certificates[certificateHash];
        require(record.exists, "SCVBT: not issued");
        require(!record.revoked, "SCVBT: already revoked");
        require(msg.sender == owner || msg.sender == record.issuer, "SCVBT: revoke not authorized");

        record.revoked = true;
        record.revokedAt = block.timestamp;

        emit CertificateRevoked(certificateHash);
    }

    function verifyCertificate(bytes32 certificateHash) external view returns (bool valid, bool revoked, address issuer, uint256 issuedAt, uint256 revokedAt) {
        CertificateRecord memory record = certificates[certificateHash];
        return (record.exists && !record.revoked, record.revoked, record.issuer, record.issuedAt, record.revokedAt);
    }
}
