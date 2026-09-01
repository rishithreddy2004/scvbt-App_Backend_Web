package com.simats.scvbt.fragments;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.simats.scvbt.R;
import com.simats.scvbt.activities.QrScannerActivity;
import com.simats.scvbt.adapters.RecordAdapter;
import com.simats.scvbt.databinding.FragmentFlowBinding;
import com.simats.scvbt.models.Certificate;
import com.simats.scvbt.network.ApiData;
import com.simats.scvbt.network.ApiException;
import com.simats.scvbt.network.AuthApi;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class FlowFragment extends Fragment {
    private static final int REQUEST_BULK_FILE = 4201;
    private static final int REQUEST_CREATE_DOWNLOAD = 4202;
    private static final int REQUEST_QR_SCAN = 4203;
    private FragmentFlowBinding binding;
    private String screen;
    private String certificateId;
    private AuthApi api;
    private JSONArray validatedBulkRows;
    private String validatedBulkSource;
    private String pendingDownloadFormat;

    @Override public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        binding = FragmentFlowBinding.inflate(inflater, container, false);
        screen = requireArguments().getString("screen", "detail");
        certificateId = requireArguments().getString("certificateId", "");
        api = AuthApi.get(requireContext());
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        reset(); render();
        return binding.getRoot();
    }

    private void reset() {
        binding.statusIcon.setVisibility(View.GONE); binding.progress.setVisibility(View.GONE); binding.list.setVisibility(View.GONE); binding.qrCard.setVisibility(View.GONE);
        binding.summaryCard.setVisibility(View.VISIBLE); binding.hashCard.setVisibility(View.VISIBLE); binding.primaryButton.setVisibility(View.VISIBLE);
        binding.secondaryButton.setVisibility(View.GONE); binding.tertiaryButton.setVisibility(View.GONE);
    }

    private void render() {
        switch (screen) {
            case "review": review(); break; case "transaction": transaction(); break; case "success": success(); break;
            case "bulk": bulk(); break; case "qr": qr(); break; case "verification_progress": verification(); break;
            case "valid": result("valid"); break; case "invalid": result("invalid"); break; case "revoked": result("revoked"); break;
            case "roll": roll(); break; case "share": share(); break; case "download": download(); break; default: detail();
        }
    }

    private void common(String title, String subtitle, String section, String body) {
        binding.title.setText(title);
        binding.subtitle.setText(subtitle);
        binding.summaryTitle.setText(section);
        binding.summaryBody.setText(body);
        String hash = arg("certificateHash", "");
        if (hash != null && !hash.trim().isEmpty()) {
            binding.hashCard.setVisibility(View.VISIBLE);
            binding.hashValue.setText(hash);
        } else {
            binding.hashCard.setVisibility(View.GONE);
        }
    }

    private void review() {
        if (!hasCertificateArgs()) { errorState("Certificate unavailable", "Create or open a certificate before reviewing it."); return; }
        Certificate c = certificateFromArgs();
        common("Review certificate", "Check every detail. Blockchain records cannot be edited after issuance.", c.title, c.student + "\nRoll no. " + c.roll + "\n" + c.issuer + "\n" + c.grade + "  |  " + c.year);
        actions("Confirm and issue", v -> open("transaction"), null, null);
    }
    private void transaction() {
        if (!hasCertificateArgs()) { errorState("Certificate unavailable", "Create or open a certificate before recording it."); return; }
        common("Record on SCVBT blockchain", "The app will submit this prepared certificate to the configured SCVBT blockchain service.", "Ready to record", "Certificate hash is ready. SCVBT records the public credential proof and never asks for private keys or seed phrases.");
        actions("Record on SCVBT blockchain", v -> recordOnBlockchain(), "Enter external hash", v -> promptTransactionHash(false));
        tertiary("Copy certificate hash", v -> copy(arg("certificateHash", "")));
    }
    private void success() {
        if (!hasCertificateArgs()) { errorState("Certificate unavailable", "Open a confirmed certificate to view its success state."); return; }
        Certificate c = certificateFromArgs();
        common("Certificate issued", "The credential is live and ready to share.", "Confirmed on blockchain", "Block " + arg("blockNumber", "--") + "\nTransaction " + arg("transactionHash", ""));
        showCertificateQr(c.id.isEmpty() ? c.hash : c.id);
        binding.statusIcon.setVisibility(View.VISIBLE); actions("View certificate", v -> open("detail"), "Share certificate", v -> open("share")); tertiary("Copy certificate hash", v -> copy(arg("certificateHash", "")));
    }
    private void bulk() {
        binding.hashCard.setVisibility(View.GONE);
        if (validatedBulkRows != null && validatedBulkRows.length() > 0) {
            common("Issuing Certificates", "Bulk certificate issuance", validatedBulkSource, validatedBulkRows.length() + " valid rows ready to issue");
            binding.list.setVisibility(View.VISIBLE);
            binding.list.setAdapter(new RecordAdapter(ApiData.issuanceRows(validatedBulkRows), null));
            actions("Start Bulk Issue (" + validatedBulkRows.length() + " certificates)", v -> createBulkBatch(), "Replace file", v -> pickBulkFile());
        } else {
            common("Issuing Certificates", "Bulk certificate issuance", "Spreadsheet import", "Upload a CSV or XLSX file containing student credentials.");
            List<String> guideRows = Arrays.asList(
                    "Upload Spreadsheet|Import CSV or XLSX file containing student credentials|START",
                    "Batch Format Guide|Required columns: studentName, rollNumber, degree, grade, passingYear|GUIDE"
            );
            binding.list.setVisibility(View.VISIBLE);
            binding.list.setAdapter(new RecordAdapter(guideRows, position -> {
                if (position == 0) pickBulkFile();
                else showBatchFormatGuide();
            }));
            actions("Start Bulk Issue", v -> pickBulkFile(), null, null);
        }
    }
    private void qr() {
        common("Scan certificate QR", "Position the complete QR code inside the frame.", "Camera ready", "The scan starts automatically when a certificate code is visible.");
        binding.summaryCard.setBackgroundResource(R.drawable.bg_flow_scan_frame); binding.hashCard.setVisibility(View.GONE);
        actions("Scan QR", v -> startQrScanner(), "Enter hash instead", v -> openPrimary(R.id.nav_verify));
        startQrScanner();
    }
    private void verification() {
        common("Verifying certificate", "Checking the credential against the blockchain record.", "Verification in progress", "Verification results are returned by the SCVBT backend.");
        binding.progress.setVisibility(View.VISIBLE); binding.hashCard.setVisibility(View.GONE);
        actions("Back to verification", v -> openPrimary(R.id.nav_verify), null, null);
    }
    private void result(String state) {
        binding.statusIcon.setVisibility(View.VISIBLE);
        Certificate c = certificateFromArgs();
        binding.qrCard.setVisibility(View.GONE);
        if ("invalid".equals(state)) {
            common("Certificate not found", "No SCVBT record matches the information provided.", "What to check", "Confirm the complete hash and try again. A missing record may also mean the credential was never issued through SCVBT.");
            binding.hashCard.setVisibility(View.GONE);
            actions("Verify another certificate", v -> openPrimary(R.id.nav_verify), null, null);
        } else if ("revoked".equals(state)) {
            common("Certificate revoked", "This credential is no longer valid.", "Credential details", certificateBody(c));
            actions("Verify another certificate", v -> openPrimary(R.id.nav_verify), null, null);
        } else {
            common("Certificate verified", "This is an authentic, active SCVBT credential.", "Credential details", certificateBody(c));
            actions("View full certificate", v -> open("detail"), "Share verification", v -> open("share"));
        }
    }
    private void roll() {
        ArrayList<String> rows = requireArguments().getStringArrayList("rows");
        String roll = requireArguments().getString("rollNumber", "");
        String jsonStr = requireArguments().getString("certificatesJson", "");
        List<Certificate> certs = null;
        if (jsonStr != null && !jsonStr.isEmpty()) {
            try {
                certs = ApiData.certificates(new org.json.JSONArray(jsonStr));
            } catch (Exception ignored) {}
        }
        int count = rows == null ? 0 : rows.size();
        common(count == 0 ? "No certificates found" : "Certificates found", count + " credentials match roll number " + roll + ".", "Roll number", roll);
        binding.hashCard.setVisibility(View.GONE);
        showList(rows == null ? new ArrayList<>() : rows, certs);
        actions("Search another roll number", v -> openPrimary(R.id.nav_verify), null, null);
    }
    private void detail() {
        if (!certificateId.isEmpty()) {
            setBusy("Loading certificate", "Fetching credential details.");
            api.get("certificates/" + ApiData.enc(certificateId), true, ApiData::certificate, new AuthApi.Callback<Certificate>() {
                @Override public void onSuccess(Certificate c) {
                    if (binding == null) return;
                    putCertificateArgs(c);
                    renderDetail(c);
                }
                @Override public void onError(ApiException error) {
                    if (binding == null) return;
                    String uuid = extractUuid(certificateId);
                    String endpoint = !uuid.isEmpty() ? "verify/certificate/" + ApiData.enc(uuid) : (certificateId.matches("0x[0-9a-fA-F]{64}") ? "verify/hash/" + ApiData.enc(certificateId) : "");
                    if (!endpoint.isEmpty()) {
                        api.get(endpoint, false, data -> {
                            JSONObject cert = data.optJSONObject("certificate");
                            return cert == null ? null : ApiData.certificate(cert);
                        }, new AuthApi.Callback<Certificate>() {
                            @Override public void onSuccess(Certificate pubCert) {
                                if (binding == null) return;
                                if (pubCert != null) {
                                    putCertificateArgs(pubCert);
                                    renderDetail(pubCert);
                                } else {
                                    errorState("Could not load certificate", error.getMessage());
                                }
                            }
                            @Override public void onError(ApiException err) {
                                if (binding != null) errorState("Could not load certificate", error.getMessage());
                            }
                        });
                    } else {
                        errorState("Could not load certificate", error.getMessage());
                    }
                }
            });
            return;
        }
        if (hasCertificateArgs()) renderDetail(certificateFromArgs());
        else errorState("Certificate unavailable", "Open a certificate from your credentials, search results, or a verified QR response.");
    }

    private void renderDetail(Certificate c) {
        reset();
        String certType = (c.certificateType == null || c.certificateType.trim().isEmpty()) ? "Degree Certificate" : c.certificateType;
        String issuedSub = (c.student == null || c.student.trim().isEmpty() || "Student".equalsIgnoreCase(c.student.trim()))
                ? "Issued by " + c.issuer
                : "Issued to " + c.student + " by " + c.issuer;
        String dateSuffix = (c.issuedAt != null && !c.issuedAt.trim().isEmpty()) ? "\nIssued Date: " + c.issuedAt : "";
        common(certType, issuedSub, "Credential details", certificateBody(c) + dateSuffix);
        showCertificateQr(c.id.isEmpty() ? c.hash : c.id);
        actions("View certificate", v -> launchCertificateView(c), "Share certificate", v -> open("share"));
        tertiary("Download options", v -> open("download"));
    }

    private void showCertificateQr(String payload) {
        if (binding == null || payload == null || payload.isEmpty()) return;
        android.graphics.Bitmap qrBmp = com.simats.scvbt.utils.QrGenerator.generate(payload, 500);
        if (qrBmp != null) {
            binding.qrCard.setVisibility(View.VISIBLE);
            binding.qrCodeImage.setImageBitmap(qrBmp);
        }
    }
    private void launchCertificateView(Certificate c) {
        if (binding == null) return;
        Intent intent = new Intent(requireContext(), com.simats.scvbt.activities.CertificateViewActivity.class);
        intent.putExtra("certificateId", c.id.isEmpty() ? certificateId : c.id);
        intent.putExtra("studentName", c.student);
        intent.putExtra("degree", c.title);
        intent.putExtra("institution", c.issuer);
        intent.putExtra("certificateType", c.certificateType);
        intent.putExtra("roll", c.roll);
        intent.putExtra("grade", c.grade);
        intent.putExtra("year", c.year);
        intent.putExtra("hash", c.id.isEmpty() ? c.hash : c.id);
        intent.putExtra("date", c.issuedAt);
        intent.putExtra("uuid", c.id.isEmpty() ? extractUuid(certificateId) : c.id);
        startActivity(intent);
    }
    private void share() {
        if (!certificateId.isEmpty()) {
            setBusy("Share certificate", "Preparing verification metadata.");
            api.get("certificates/" + ApiData.enc(certificateId) + "/share", true, new AuthApi.Callback<JSONObject>() {
                @Override public void onSuccess(JSONObject data) { if (binding != null) renderShare(data.optString("verificationUrl", ""), data.optString("certificateHash", arg("certificateHash", ""))); }
                @Override public void onError(ApiException error) { if (binding != null) errorState("Could not prepare share", error.getMessage()); }
            });
            return;
        }
        if (arg("certificateHash", "").isEmpty()) errorState("Share unavailable", "Open a real certificate before sharing.");
        else renderShare("", arg("certificateHash", ""));
    }

    private void renderShare(String url, String hash) {
        reset();
        String link = url == null ? "" : url;
        common("Share certificate", "Anyone with this link can verify the public credential.", arg("studentName", "Credential"), arg("degree", "Certificate") + "\n" + arg("issuer", "SCVBT") + "\nPublic verification link");
        String shareText = link.isEmpty() ? "Verify this SCVBT certificate hash: " + hash : "Verify my SCVBT certificate: " + link;
        actions("Open share sheet", v -> { Intent intent = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText); startActivity(Intent.createChooser(intent, "Share certificate")); }, link.isEmpty() ? "Copy certificate hash" : "Copy verification link", v -> copy(link.isEmpty() ? hash : link));
        tertiary("Copy certificate hash", v -> copy(hash));
    }
    private void download() {
        common("Download certificate", "Choose the format that works for you.", arg("degree", "Certificate record"), arg("issuer", "Issuing institution") + "  |  " + arg("passingYear", "Year") + "  |  " + arg("status", "Status"));
        binding.hashCard.setVisibility(View.GONE); binding.list.setVisibility(View.VISIBLE); binding.list.setAdapter(new RecordAdapter(Arrays.asList("PDF certificate|Print-ready with QR verification|DOWNLOAD", "Credential data|Certificate and blockchain JSON|DOWNLOAD"), position -> download(position == 0 ? "pdf" : "json"))); binding.primaryButton.setVisibility(View.GONE);
    }

    private void showList(List<String> rows, List<Certificate> certs) {
        binding.list.setVisibility(View.VISIBLE);
        binding.list.setAdapter(new RecordAdapter(rows, position -> {
            if (position < 0 || position >= rows.size()) return;
            if (certs != null && position < certs.size()) {
                Certificate c = certs.get(position);
                if (c != null) {
                    Bundle args = new Bundle();
                    args.putString("screen", c.status == Certificate.Status.REVOKED ? "revoked" : "valid");
                    putCertificateArgs(args, c);
                    NavHostFragment.findNavController(this).navigate(R.id.flowFragment, args);
                    return;
                }
            }
            String[] fields = rows.get(position).split("\\|", -1);
            if (fields.length > 3 && !fields[3].isEmpty()) {
                Bundle args = new Bundle();
                args.putString("screen", "detail");
                args.putString("certificateId", fields[3]);
                NavHostFragment.findNavController(this).navigate(R.id.flowFragment, args);
            } else toast(screen.equals("download") ? "Preparing download" : "Certificate details unavailable");
        }));
    }

    private void showList(List<String> rows) {
        showList(rows, null);
    }
    private void actions(String primary, View.OnClickListener primaryListener, String secondary, View.OnClickListener secondaryListener) {
        binding.primaryButton.setText(primary); binding.primaryButton.setOnClickListener(primaryListener);
        if (secondary != null) { binding.secondaryButton.setVisibility(View.VISIBLE); binding.secondaryButton.setText(secondary); binding.secondaryButton.setOnClickListener(secondaryListener); }
    }
    private void tertiary(String text, View.OnClickListener listener) { binding.tertiaryButton.setVisibility(View.VISIBLE); binding.tertiaryButton.setText(text); binding.tertiaryButton.setOnClickListener(listener); }
    private void open(String target) { Bundle args = new Bundle(requireArguments()); args.putString("screen", target); NavHostFragment.findNavController(this).navigate(R.id.flowFragment, args); }
    private void feature(String target, String certificateId) { Bundle args = new Bundle(); args.putString("feature", target); args.putString("certificateId", certificateId); NavHostFragment.findNavController(this).navigate(R.id.featureFragment, args); }
    private void openPrimary(int destination) { NavHostFragment.findNavController(this).navigate(destination); }
    private void toast(String text) { android.widget.Toast.makeText(requireContext(), text, android.widget.Toast.LENGTH_SHORT).show(); }
    private void copy(String text) { ((ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("SCVBT", text)); toast("Copied to clipboard"); }
    private String arg(String key, String fallback) { String v = requireArguments().getString(key); return v == null || v.isEmpty() ? fallback : v; }
    private Certificate certificateFromArgs() { return new Certificate(arg("degree", "Certificate"), arg("certificateType", "Degree Certificate"), arg("issuer", "University"), arg("studentName", "Student"), arg("rollNumber", ""), arg("grade", ""), arg("passingYear", ""), arg("certificateHash", ""), "revoked".equals(screen) ? Certificate.Status.REVOKED : Certificate.Status.VERIFIED, certificateId, "", arg("blockNumber", ""), ""); }
    private boolean hasCertificateArgs() { return !arg("certificateHash", "").isEmpty() || !arg("degree", "").isEmpty() || !certificateId.isEmpty(); }
    private String certificateBody(Certificate c) {
        StringBuilder sb = new StringBuilder();
        if (c.student != null && !c.student.isEmpty() && !"Student".equalsIgnoreCase(c.student)) {
            sb.append("Student Name: ").append(c.student).append("\n");
        }
        if (c.title != null && !c.title.isEmpty()) {
            sb.append("Course: ").append(c.title).append("\n");
        }
        if (c.roll != null && !c.roll.isEmpty()) {
            sb.append("Roll Number: ").append(c.roll).append("\n");
        }
        if (c.issuer != null && !c.issuer.isEmpty()) {
            sb.append("Issuing Institution: ").append(c.issuer).append("\n");
        }
        if (c.grade != null && !c.grade.isEmpty()) {
            sb.append("Grade / CGPA: ").append(c.grade).append("\n");
        }
        if (c.year != null && !c.year.isEmpty() && !"0".equals(c.year)) {
            sb.append("Passing Year: ").append(c.year).append("\n");
        }
        if (c.blockNumber != null && !c.blockNumber.isEmpty()) {
            sb.append("Blockchain Record: ").append(c.blockNumber.startsWith("Block") ? c.blockNumber : "Block " + c.blockNumber);
        }
        String res = sb.toString().trim();
        return res.isEmpty() ? (c.title + "\n" + c.issuer) : res;
    }
    private String empty(String value, String fallback) { return value == null || value.isEmpty() ? fallback : value; }
    private void setBusy(String title, String message) { reset(); common(title, message, "Loading", ""); binding.progress.setVisibility(View.VISIBLE); binding.hashCard.setVisibility(View.GONE); binding.primaryButton.setVisibility(View.GONE); }
    private void errorState(String title, String message) { reset(); common(title, message, "Try again", "The request did not complete. Check the connection and retry."); binding.hashCard.setVisibility(View.GONE); actions("Retry", v -> render(), "Back", v -> NavHostFragment.findNavController(this).popBackStack()); }
    private void putCertificateArgs(Bundle args, Certificate c) { if (args == null || c == null) return; args.putString("certificateId", c.id); args.putString("degree", c.title); args.putString("certificateType", c.certificateType); args.putString("issuer", c.issuer); args.putString("studentName", c.student); args.putString("rollNumber", c.roll); args.putString("grade", c.grade); args.putString("passingYear", c.year); args.putString("certificateHash", c.hash); args.putString("blockNumber", c.blockNumber); }
    private void putCertificateArgs(Certificate c) { putCertificateArgs(requireArguments(), c); }

    private void startQrScanner() {
        startActivityForResult(new Intent(requireContext(), QrScannerActivity.class), REQUEST_QR_SCAN);
    }

    private void verifyQr(String payload) {
        if (payload == null || payload.trim().isEmpty()) {
            errorState("QR empty", "No verification data found in the scanned QR code.");
            return;
        }
        String clean = payload.trim();
        String uuid = extractUuid(clean);
        setBusy("Verifying certificate", "Resolving QR verification reference.");
        if (!uuid.isEmpty()) {
            api.get("verify/certificate/" + ApiData.enc(uuid), false, data -> {
                JSONObject cert = data.optJSONObject("certificate");
                Certificate c = cert == null ? null : ApiData.certificate(cert);
                return new QrResult(data.optString("verificationStatus", "NOT_FOUND"), c);
            }, new AuthApi.Callback<QrResult>() {
                @Override public void onSuccess(QrResult result) {
                    if (binding == null) return;
                    Bundle args = new Bundle();
                    args.putString("screen", "REVOKED".equals(result.status) ? "revoked" : "VALID".equals(result.status) ? "valid" : "invalid");
                    if (result.certificate != null) putCertificateArgs(args, result.certificate);
                    NavHostFragment.findNavController(FlowFragment.this).navigate(R.id.flowFragment, args);
                }
                @Override public void onError(ApiException error) { if (binding != null) errorState("Could not verify QR", error.getMessage()); }
            });
        } else if (clean.matches("0x[0-9a-fA-F]{64}")) {
            api.get("verify/hash/" + ApiData.enc(clean), false, data -> {
                JSONObject cert = data.optJSONObject("certificate");
                Certificate c = cert == null ? null : ApiData.certificate(cert);
                return new QrResult(data.optString("verificationStatus", "NOT_FOUND"), c);
            }, new AuthApi.Callback<QrResult>() {
                @Override public void onSuccess(QrResult result) {
                    if (binding == null) return;
                    Bundle args = new Bundle();
                    args.putString("screen", "REVOKED".equals(result.status) ? "revoked" : "VALID".equals(result.status) ? "valid" : "invalid");
                    if (result.certificate != null) putCertificateArgs(args, result.certificate);
                    NavHostFragment.findNavController(FlowFragment.this).navigate(R.id.flowFragment, args);
                }
                @Override public void onError(ApiException error) { if (binding != null) errorState("Could not verify QR", error.getMessage()); }
            });
        } else {
            errorState("QR not recognized", "Scanned QR code: " + clean + "\nThis QR code does not match any valid SCVBT certificate format.");
        }
    }

    private String extractUuid(String payload) {
        if (payload == null) return "";
        String value = payload.trim();
        int slash = value.lastIndexOf('/');
        if (slash >= 0) value = value.substring(slash + 1);
        return value.matches("[0-9a-fA-F-]{36}") ? value : "";
    }

    private void promptTransactionHash(boolean revocation) {
        final android.widget.EditText input = new android.widget.EditText(requireContext());
        input.setSingleLine(true);
        input.setHint("0x transaction hash");
        input.setTextColor(requireContext().getColor(R.color.scvbt_text));
        input.setHintTextColor(requireContext().getColor(R.color.scvbt_text_secondary));
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle(revocation ? "Submit revocation transaction" : "Submit issuance transaction")
                .setMessage("Paste an externally broadcast transaction hash. Do not paste private keys.")
                .setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Submit", (dialog, which) -> submitTransaction(input.getText().toString().trim(), revocation))
                .show();
    }

    private void submitTransaction(String txHash, boolean revocation) {
        if (certificateId.isEmpty()) { toast("Certificate id missing"); return; }
        if (!txHash.matches("0x[0-9a-fA-F]{64}")) { toast("Enter a valid transaction hash"); return; }
        setBusy("Confirming transaction", "SCVBT is verifying the blockchain receipt.");
        String path = "university/certificates/" + ApiData.enc(certificateId) + (revocation ? "/revocation-transaction" : "/transaction");
        api.post(path, AuthApi.json("transactionHash", txHash), true, ApiData::certificate, new AuthApi.Callback<Certificate>() {
            @Override public void onSuccess(Certificate c) {
                if (binding == null) return;
                putCertificateArgs(c);
                requireArguments().putString("transactionHash", txHash);
                screen = revocation ? "revoked" : "success";
                reset(); render();
            }
            @Override public void onError(ApiException error) { if (binding != null) errorState("Transaction not confirmed", error.getMessage()); }
        });
    }

    private void recordOnBlockchain() {
        if (certificateId.isEmpty()) { toast("Certificate id missing"); return; }
        setBusy("Recording on blockchain", "SCVBT is submitting this certificate to the configured Hardhat/RPC contract.");
        api.post("university/certificates/" + ApiData.enc(certificateId) + "/record", AuthApi.json(), true, ApiData::certificate, new AuthApi.Callback<Certificate>() {
            @Override public void onSuccess(Certificate c) {
                if (binding == null) return;
                putCertificateArgs(c);
                requireArguments().putString("transactionHash", c.transactionHash);
                screen = "success";
                reset(); render();
            }
            @Override public void onError(ApiException error) { if (binding != null) errorState("Blockchain record failed", error.getMessage()); }
        });
    }

    private void showBatchFormatGuide() {
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle("Batch Format Guide")
                .setMessage("Your CSV or XLSX spreadsheet must contain a header row with the following column names:\n\n"
                        + "• studentName (e.g. Shashank Preetham)\n"
                        + "• rollNumber (e.g. 192211661)\n"
                        + "• degree (e.g. B.Tech Computer Science)\n"
                        + "• grade (e.g. 8.7 or A+)\n"
                        + "• passingYear (e.g. 2026)\n\n"
                        + "Make sure each row contains valid student credentials before uploading.")
                .setPositiveButton("Select CSV / XLSX", (dialog, which) -> pickBulkFile())
                .setNegativeButton("Close", null)
                .show();
    }

    private void pickBulkFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, REQUEST_BULK_FILE);
    }

    private void validateBulkFile(Uri uri) {
        setBusy("Validating file", "Checking certificate rows before issuance.");
        api.multipartFile("university/certificates/bulk/validate", uri, "file", true, new AuthApi.Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject data) {
                if (binding == null) return;
                validatedBulkRows = data.optJSONArray("validData");
                validatedBulkSource = data.optString("sourceFileName", "upload");
                reset();
                common("Bulk issuance", "Validation complete.", validatedBulkSource, data.optInt("validRows", 0) + " valid rows  |  " + data.optInt("invalidRows", 0) + " invalid rows");
                binding.hashCard.setVisibility(View.GONE);
                binding.list.setVisibility(View.VISIBLE);
                binding.list.setAdapter(new RecordAdapter(ApiData.issuanceRows(validatedBulkRows), null));
                actions("Issue validated batch", v -> createBulkBatch(), "Replace file", v -> pickBulkFile());
            }
            @Override public void onError(ApiException error) { if (binding != null) errorState("File validation failed", error.getMessage()); }
        });
    }

    private void createBulkBatch() {
        if (validatedBulkRows == null || validatedBulkRows.length() == 0) { toast("Validate a file first"); return; }
        setBusy("Issuing certificates", "Creating the validated certificate batch.");
        api.post("university/certificates/bulk", AuthApi.json("rows", validatedBulkRows, "sourceFileName", validatedBulkSource), true, new AuthApi.Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject data) {
                if (binding == null) return;
                reset();
                common("Batch created", "Certificates were queued without background services.", data.optString("batchId", "Batch"), data.optInt("completed", 0) + " completed  |  " + data.optInt("failed", 0) + " failed\nStatus: " + data.optString("status", ""));
                binding.hashCard.setVisibility(View.GONE);
                actions("View batch progress", v -> openFeature("bulk_progress", data.optString("batchId", "")), null, null);
            }
            @Override public void onError(ApiException error) { if (binding != null) errorState("Batch issue failed", error.getMessage()); }
        });
    }

    private void download(String format) {
        if (certificateId.isEmpty()) { toast("Open a certificate first"); return; }
        String extension = "pdf".equals(format) ? "pdf" : "json";
        String name = "scvbt-certificate-" + certificateId + "." + extension;
        pendingDownloadFormat = extension;
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("pdf".equals(format) ? "application/pdf" : "application/json");
        intent.putExtra(Intent.EXTRA_TITLE, name);
        startActivityForResult(intent, REQUEST_CREATE_DOWNLOAD);
    }

    private void saveDownload(Uri destination) {
        String extension = pendingDownloadFormat == null ? "pdf" : pendingDownloadFormat;
        if ("pdf".equals(extension) && hasCertificateArgs()) {
            saveCertificateDesignPdf(destination);
            return;
        }
        setBusy("Preparing download", "Saving " + extension.toUpperCase(java.util.Locale.ROOT) + " export.");
        api.downloadToUri("certificates/" + ApiData.enc(certificateId) + "/download/" + extension, destination, new AuthApi.Callback<Void>() {
            @Override public void onSuccess(Void value) { if (binding != null) { toast("Certificate saved"); reset(); download(); } }
            @Override public void onError(ApiException error) { if (binding != null) errorState("Download failed", error.getMessage()); }
        });
    }

    private void saveCertificateDesignPdf(Uri destination) {
        setBusy("Preparing download", "Rendering certificate design.");
        new Handler(Looper.getMainLooper()).post(() -> {
            if (binding == null || getContext() == null) return;
            try {
                Certificate c = certificateFromArgs();
                String institution = c.issuer;
                String instText = (institution == null || institution.isEmpty() || institution.equalsIgnoreCase("University"))
                        ? "SAVEETHA UNIVERSITY" : institution.toUpperCase();
                if (!instText.contains("UNIVERSITY") && !instText.contains("COLLEGE") && !instText.contains("INSTITUTE"))
                    instText += " UNIVERSITY";
                String cleanType = (c.certificateType == null || c.certificateType.isEmpty() ? "DEGREE" : c.certificateType.toUpperCase())
                        .replace(" CERTIFICATE", "").replace("CERTIFICATE", "").trim();
                if (cleanType.isEmpty()) cleanType = "DEGREE";

                android.view.View root = android.view.LayoutInflater.from(requireContext())
                        .inflate(R.layout.activity_certificate_view, null, false);
                android.view.View container = root.findViewById(R.id.certificateContainer);

                ((android.widget.TextView) root.findViewById(R.id.tvInstitution)).setText(instText);
                android.widget.TextView tvSig = root.findViewById(R.id.tvSignature);
                if (tvSig != null) tvSig.setText(pdfTitleCase(institution == null || institution.isEmpty() || institution.equalsIgnoreCase("University") ? "Saveetha" : institution));
                String studentName = (c.student == null || c.student.isEmpty() || "Student".equalsIgnoreCase(c.student)) ? "Unknown Student" : c.student;
                ((android.widget.TextView) root.findViewById(R.id.tvStudentName)).setText(studentName);
                ((android.widget.TextView) root.findViewById(R.id.tvDegree)).setText(pdfTitleCase(c.title == null ? "Certificate" : c.title));
                ((android.widget.TextView) root.findViewById(R.id.tvType)).setText("OF " + cleanType + " COMPLETION");
                android.widget.TextView tvRoll = root.findViewById(R.id.tvRoll);
                if (c.roll != null && !c.roll.isEmpty()) tvRoll.setText("Roll No: " + c.roll);
                else tvRoll.setVisibility(android.view.View.GONE);
                android.widget.TextView tvGrade = root.findViewById(R.id.tvGrade);
                if (c.grade != null && !c.grade.isEmpty()) {
                    String gt = "with Grade / CGPA: " + c.grade;
                    if (c.year != null && !c.year.isEmpty() && !"0".equals(c.year)) gt += " \u00b7 Class of " + c.year;
                    tvGrade.setText(gt);
                } else tvGrade.setVisibility(android.view.View.GONE);
                String date = c.issuedAt;
                if (date != null && date.contains("T")) date = date.substring(0, date.indexOf("T"));
                ((android.widget.TextView) root.findViewById(R.id.tvDate)).setText("Date: " + (date == null ? "" : date));
                ((android.widget.TextView) root.findViewById(R.id.tvHash)).setText("Hash: " + (c.hash == null ? "" : c.hash));
                String uuid = (c.id == null || c.id.isEmpty()) ? certificateId : c.id;
                android.graphics.Bitmap qrBmp = com.simats.scvbt.utils.QrGenerator.generate("scvbt://verify?uuid=" + uuid, 300);
                if (qrBmp != null) ((android.widget.ImageView) root.findViewById(R.id.ivQr)).setImageBitmap(qrBmp);

                int widthPx = 1080;
                container.measure(
                    android.view.View.MeasureSpec.makeMeasureSpec(widthPx, android.view.View.MeasureSpec.EXACTLY),
                    android.view.View.MeasureSpec.makeMeasureSpec(0, android.view.View.MeasureSpec.UNSPECIFIED));
                container.layout(0, 0, container.getMeasuredWidth(), container.getMeasuredHeight());

                android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(
                    container.getMeasuredWidth(), container.getMeasuredHeight(), android.graphics.Bitmap.Config.ARGB_8888);
                android.graphics.Canvas cv = new android.graphics.Canvas(bmp);
                cv.drawColor(android.graphics.Color.WHITE);
                container.draw(cv);

                new Thread(() -> {
                    android.graphics.pdf.PdfDocument pdf = new android.graphics.pdf.PdfDocument();
                    android.graphics.pdf.PdfDocument.PageInfo pi =
                        new android.graphics.pdf.PdfDocument.PageInfo.Builder(bmp.getWidth(), bmp.getHeight(), 1).create();
                    android.graphics.pdf.PdfDocument.Page page = pdf.startPage(pi);
                    page.getCanvas().drawBitmap(bmp, 0, 0, null);
                    pdf.finishPage(page);
                    try {
                        java.io.OutputStream os = requireContext().getContentResolver().openOutputStream(destination);
                        if (os != null) { pdf.writeTo(os); os.close(); }
                        pdf.close(); bmp.recycle();
                        new Handler(Looper.getMainLooper()).post(() -> { if (binding != null) { toast("Certificate PDF saved"); reset(); download(); } });
                    } catch (Exception e) {
                        pdf.close(); bmp.recycle();
                        new Handler(Looper.getMainLooper()).post(() -> { if (binding != null) errorState("Download failed", e.getMessage()); });
                    }
                }).start();
            } catch (Exception e) {
                if (binding != null) errorState("Download failed", e.getMessage());
            }
        });
    }

    private static String pdfTitleCase(String s) {
        if (s == null || s.isEmpty()) return s;
        String[] words = s.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String w : words) if (!w.isEmpty()) sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1).toLowerCase()).append(" ");
        return sb.toString().trim();
    }

    private void openFeature(String target, String id) {
        Bundle args = new Bundle();
        args.putString("feature", target);
        if (id != null && !id.isEmpty()) args.putString("batchId", id);
        NavHostFragment.findNavController(this).navigate(R.id.featureFragment, args);
    }

    @Override public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        if (requestCode == REQUEST_QR_SCAN) {
            if (resultCode == android.app.Activity.RESULT_OK && data != null) {
                String payload = data.getStringExtra(QrScannerActivity.EXTRA_QR_PAYLOAD);
                if (payload != null) verifyQr(payload);
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_BULK_FILE && resultCode == android.app.Activity.RESULT_OK && data != null && data.getData() != null) validateBulkFile(data.getData());
        if (requestCode == REQUEST_CREATE_DOWNLOAD && resultCode == android.app.Activity.RESULT_OK && data != null && data.getData() != null) saveDownload(data.getData());
    }

    private static final class QrResult {
        final String status; final Certificate certificate;
        QrResult(String status, Certificate certificate) { this.status = status; this.certificate = certificate; }
    }
    @Override public void onDestroyView() { super.onDestroyView(); binding = null; }
}
