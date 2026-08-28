# Android Integration Map

Configure one build-time base URL ending in `/api/v1/`. Send JSON with `Content-Type: application/json`, Bearer access tokens on protected calls, and retry once through `/auth/refresh` after a token-expiry `401`. Store refresh tokens in encrypted Android storage; never log tokens. Render server timestamps in the device locale.

| Android screen/feature | Backend operation |
|---|---|
| Register | `POST /auth/register`; Student registration includes required `rollNumber` and `degree`; University registration includes institution name plus optional institution code/location; wallet linking/authorization happens later |
| Email OTP / resend | `POST /auth/verify-email`, `POST /auth/resend-otp` |
| Login | `POST /auth/login` |
| Forgot password | `POST /auth/forgot-password` |
| Reset OTP / new password | `POST /auth/verify-reset-otp`, `POST /auth/reset-password` |
| Session refresh / logout | `POST /auth/refresh`, `POST /auth/logout` or `/auth/logout-all` |
| Wallet linking | `PUT /profile/wallet` |
| Student Home | `GET /student/dashboard` |
| Recent/all credentials | `GET /student/certificates` |
| Certificate detail | `GET /certificates/{uuid}` for authenticated owner; Student list may also use `GET /student/certificates/{uuid}` |
| Credential history | `GET /certificates/{uuid}/timeline` |
| Share | `GET /certificates/{uuid}/share`; Android launches share sheet |
| Download | `GET /certificates/{uuid}/download/pdf` or `/download/json` |
| Student activity | `GET /student/activity` |
| Student/University profile | `GET/PATCH /profile` |
| Change password | `POST /profile/change-password` |
| Settings: notification preferences | `GET/PATCH /profile/notification-preferences` |
| Notifications | `GET /notifications`, `PATCH /notifications/{uuid}/read`, `POST /notifications/read-all` |
| Verify by hash | `GET /verify/hash/{certificateHash}` |
| Verify by roll number | `GET /verify/roll-number` with `rollNumber`, optional `universityId`, pagination |
| QR scanner/result | QR contains stable UUID/URI; resolve with `GET /verify/certificate/{uuid}` |
| Valid/revoked/not found result | Use `verificationStatus`; never infer validity client-side |
| University Home | `GET /university/dashboard` |
| Issue/review/hash | `POST /university/certificates` with optional `Idempotency-Key` |
| Blockchain record confirmation | `POST /university/certificates/{uuid}/record`; external fallback: `/transaction` |
| Transaction progress/success/error | `GET /certificates/{uuid}/transaction-status` |
| Bulk file validation | Multipart `POST /university/certificates/bulk/validate` |
| Bulk issuance/progress | `POST /university/certificates/bulk`, `GET /university/certificate-batches/{uuid}` |
| Revoke confirmation | `POST /university/certificates/{uuid}/revoke`, then `/revocation-transaction` |
| Manage issuers | `GET /university/issuers`; issuer mutations are not exposed until real contract-owner authorization exists |
| Analytics | `GET /university/analytics` |
| Search | `GET /certificates/search?q=&status=&year=&page=&limit=` |
| Network | `GET /blockchain/network` |
| Explorer / block detail | `GET /blockchain/blocks`, `GET /blockchain/blocks/{blockNumber}` |
| Gas estimator | `GET /blockchain/gas-estimate` |
| Smart contract | `GET /blockchain/contract` |
| Offline/loading/error | Derived from transport state and status codes; no dedicated endpoint |
| Onboarding, FAQ, About, How It Works | Static Android resources; no API |

## Client Rules

- Roles are exactly `STUDENT` and `UNIVERSITY`; public verification sends no synthetic role.
- Do not submit private keys, mnemonics, OTPs in logs, or arbitrary certificate data from QR.
- Treat `422` field errors as inline validation, `401` as authentication/refresh, `403` as capability denial, `409` as duplicate/state conflict, `429` as retry-after, and `503` as mail/RPC dependency unavailable.
- Paginate every feed. Do not request more than 100 records.
- University issuance/revocation uses the backend's configured Hardhat/RPC contract through `/record` and `/record-revocation`. The external transaction-hash endpoints remain only as fallback integration points for deployments that broadcast outside SCVBT.
