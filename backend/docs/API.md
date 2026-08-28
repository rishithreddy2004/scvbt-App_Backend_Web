# SCVBT API v1

Base path: `/api/v1`. JSON uses camelCase. Protected calls send `Authorization: Bearer <accessToken>`. List endpoints accept `page` (default 1) and `limit` (default 20, maximum 100).

Success envelope: `{"success":true,"message":"...","data":{}}`. Errors use `{"success":false,"message":"...","errors":{}}` with appropriate `400/401/403/404/409/422/429/500/503` status. Dates are UTC ISO-8601.

## Authorization Matrix

| Capability | Public | Student | University |
|---|---:|---:|---:|
| Health, network, public verification | Yes | Yes | Yes |
| View own credentials/activity | No | Own only | No |
| Profile, notifications, preferences | No | Own only | Own only |
| Issue, bulk issue, revoke, analytics | No | No | Own university only |
| Issuer management | No | No | Own university; capability may be disabled |

`STUDENT` and `UNIVERSITY` are the only account roles. Public verification is a capability, not a role.

## Authentication

| Method and path | Access | Request / result |
|---|---|---|
| `POST /auth/register` | Public | `{fullName,email,password,confirmPassword,role,rollNumber?,degree?,institutionName?,institutionCode?,location?}`; Student accounts require `rollNumber` and `degree`; University accounts require `institutionName`; wallet linking/authorization happens later through profile/admin setup; creates unverified account and sends OTP; `201` |
| `POST /auth/verify-email` | Public | `{email,otp}`; verifies one-time email OTP |
| `POST /auth/resend-otp` | Public | `{email}`; generic response, cooldown enforced |
| `POST /auth/login` | Public | `{email,password,deviceName?}`; returns access/rotating refresh tokens and user |
| `POST /auth/refresh` | Public | `{refreshToken,deviceName?}`; revokes old token and returns new pair |
| `POST /auth/logout` | Authenticated | `{refreshToken}`; revokes submitted token |
| `POST /auth/logout-all` | Authenticated | Revokes all refresh tokens |
| `POST /auth/forgot-password` | Public | `{email}`; always returns generic response |
| `POST /auth/verify-reset-otp` | Public | `{email,otp}`; returns short-lived raw reset token once |
| `POST /auth/reset-password` | Public | `{resetToken,newPassword,confirmPassword}`; consumes token and revokes sessions |

Registration may return `503` if mail delivery fails while retaining the unverified account for resend. Login requires an active, email-verified account. OTP/reset/login endpoints are rate-limited.

## Profiles And Preferences

| Method and path | Access | Request / result |
|---|---|---|
| `GET /profile` | Authenticated | Role-aware current profile |
| `PATCH /profile` | Authenticated | Safe editable fields only; cannot change role/certificate facts |
| `PUT /profile/wallet` | Authenticated | `{walletAddress}`; public Ethereum address only |
| `POST /profile/change-password` | Authenticated | `{currentPassword,newPassword,confirmPassword}`; revokes other sessions |
| `GET /profile/notification-preferences` | Authenticated | Four notification flags |
| `PATCH /profile/notification-preferences` | Authenticated | Any of `certificateIssued`, `certificateVerified`, `certificateRevoked`, `networkActivity` |
| `GET/PATCH /student/profile` | Student | Student-safe profile alias; own account only |

## Student

| Method and path | Access | Result / query |
|---|---|---|
| `GET /student/dashboard` | Student | Summary plus bounded recent credentials |
| `GET /student/certificates` | Student | Paginated own credentials; `status`, `year`, `university` filters |
| `GET /student/certificates/{uuid}` | Student | Own private certificate detail |
| `GET /student/activity` | Student | Paginated issuance, verification, and revocation events |

Authenticated owners can use `GET /certificates/{uuid}/timeline`, `/share`, `/download/json`, and `/download/pdf`. Downloads contain public certificate facts only and never fake a university signature.

## University Certificates

| Method and path | Access | Request / result |
|---|---|---|
| `GET /university/dashboard` | University | Own issuance summary and recent records |
| `POST /university/certificates` | University | Certificate fields; optional `Idempotency-Key`; returns pending UUID, canonical data, hash |
| `POST /university/certificates/{uuid}/record` | University owner | Sends the certificate hash to the configured Hardhat/RPC contract and confirms the receipt/event |
| `POST /university/certificates/{uuid}/transaction` | University owner | `{transactionHash}`; verifies issuance receipt before confirmation |
| `POST /university/certificates/{uuid}/revoke` | University owner | `{reason}`; prepares revocation without changing confirmed status |
| `POST /university/certificates/{uuid}/record-revocation` | University owner | Sends revocation to the configured Hardhat/RPC contract and confirms the receipt/event |
| `POST /university/certificates/{uuid}/revocation-transaction` | University owner | `{transactionHash}`; marks revoked only after receipt/event verification |
| `GET /university/analytics` | University | Own confirmed/revoked/verification totals and monthly trend |

Create input: `{studentName,rollNumber,degree,programme?,grade,passingYear,studentUserId?}`. Duplicate deterministic hashes return `409`; validation returns `422`; unauthorized ownership returns `404` or `403` without leaking records.

## Bulk And Issuers

| Method and path | Access | Request / result |
|---|---|---|
| `POST /university/certificates/bulk/validate` | University | Multipart `file` (`csv`/`xlsx`); validates content, size, and each row |
| `POST /university/certificates/bulk` | University | Validated upload/reference; creates bounded batch and items |
| `GET /university/certificate-batches/{uuid}` | University owner | Counts and `VALIDATED/PROCESSING/COMPLETED/PARTIAL/FAILED` status |
| `GET /university/issuers` | University | Paginated own issuers |
Issuer mutation endpoints are intentionally not exposed. Normal University users are not assumed to hold contract-owner authority; `GET /university/issuers` returns `managementEnabled: false` until the deployed contract provides a correctly authorized capability.

Issuer writes return `503`/`403` when the configured contract cannot authorize that operation; they never emulate owner authority.

## Certificate Detail, Export, And Search

| Method and path | Access | Result / query |
|---|---|---|
| `GET /certificates/{uuid}` | Authenticated owner | Public-safe certificate detail for Student or University owner |
| `GET /certificates/{uuid}/transaction-status` | Authenticated owner | `PENDING/BROADCAST/CONFIRMING/CONFIRMED/FAILED`, receipt metadata |
| `GET /certificates/{uuid}/timeline` | Authenticated owner | Persisted certificate events only |
| `GET /certificates/{uuid}/share` | Authenticated owner | Verification URL, QR payload, hash, public metadata |
| `GET /certificates/{uuid}/download/pdf` | Authenticated owner | `application/pdf` certificate export |
| `GET /certificates/{uuid}/download/json` | Authenticated owner | Public-safe structured export |
| `GET /certificates/search` | Authenticated | Role-scoped `q,status,year,page,limit` search |

PDFs contain verification facts and QR references, not fabricated signatures. Image export is intentionally omitted; Android can share the PDF/JSON.

## Public Verification

| Method and path | Access | Result |
|---|---|---|
| `GET /verify/hash/{certificateHash}` | Public | `VALID`, `REVOKED`, or `NOT_FOUND` plus public DTO |
| `GET /verify/roll-number?rollNumber=...&universityId=...` | Public | Paginated public summaries |
| `GET /verify/certificate/{uuid}` | Public | QR/URI resolution to verification result |

Only blockchain-confirmed certificates return `VALID`; revoked records return `REVOKED`; pending/failed/unknown records do not return valid. Verification attempts are recorded with minimal hashed network metadata and rate-limited.

## Notifications

| Method and path | Access | Result |
|---|---|---|
| `GET /notifications` | Authenticated | Paginated own notifications |
| `PATCH /notifications/{uuid}/read` | Owner | Marks one notification read |
| `POST /notifications/read-all` | Authenticated | Marks current user's notifications read |

## Blockchain

| Method and path | Access | Result / query |
|---|---|---|
| `GET /blockchain/network` | Public | Hardhat/RPC network status, chain ID, latest block, gas, contract |
| `GET /blockchain/blocks?limit=20` | Public | Up to 100 SCVBT-relevant blocks |
| `GET /blockchain/blocks/{blockNumber}` | Public | Block timestamp and relevant credential transactions |
| `GET /blockchain/gas-estimate` | Public | RPC gas information; no invented fiat value |
| `GET /blockchain/contract` | Public | Address, network, chain, version/capabilities |

## Operations

`GET /health` is public and returns API/database readiness without configuration values. Static onboarding, FAQ, About, and How It Works content remains in Android and has no API.
