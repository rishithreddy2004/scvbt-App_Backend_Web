package com.simats.scvbt.models;

public class Certificate {
    public enum Status { VERIFIED, PENDING, REVOKED, INVALID }
    public final String title, certificateType, issuer, student, roll, grade, year, hash;
    public final String id, issuedAt, blockNumber, transactionHash;
    public final Status status;
    public Certificate(String title, String issuer, String student, String roll, String grade, String year, String hash, Status status) {
        this(title, "Degree Certificate", issuer, student, roll, grade, year, hash, status, "", "", "", "");
    }
    public Certificate(String title, String issuer, String student, String roll, String grade, String year, String hash,
                       Status status, String id, String issuedAt, String blockNumber, String transactionHash) {
        this(title, "Degree Certificate", issuer, student, roll, grade, year, hash, status, id, issuedAt, blockNumber, transactionHash);
    }
    public Certificate(String title, String certificateType, String issuer, String student, String roll, String grade, String year, String hash,
                       Status status, String id, String issuedAt, String blockNumber, String transactionHash) {
        this.title=title;
        this.certificateType=(certificateType == null || certificateType.isEmpty()) ? "Degree Certificate" : certificateType;
        this.issuer=issuer; this.student=student; this.roll=roll; this.grade=grade; this.year=year; this.hash=hash; this.status=status;
        this.id=id; this.issuedAt=issuedAt; this.blockNumber=blockNumber; this.transactionHash=transactionHash;
    }
}
