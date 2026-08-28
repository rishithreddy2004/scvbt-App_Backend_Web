package com.simats.scvbt.fragments;

import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.simats.scvbt.R;
import com.simats.scvbt.databinding.FragmentVerifyBinding;
import com.simats.scvbt.models.Certificate;
import com.simats.scvbt.network.ApiData;
import com.simats.scvbt.network.ApiException;
import com.simats.scvbt.network.AuthApi;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class VerifyFragment extends Fragment {
    public enum VerificationMethod { HASH, ROLL_NUMBER, QR }

    private static final String STATE_METHOD = "verification_method";
    private static final String STATE_HASH = "verification_hash";
    private static final String STATE_ROLL = "verification_roll";
    private static final String STATE_INSTITUTION = "verification_institution";
    private static final Pattern CERTIFICATE_HASH = Pattern.compile("0x[0-9a-fA-F]{64}");

    private FragmentVerifyBinding binding;
    private VerificationMethod method = VerificationMethod.HASH;
    private String hashValue = "";
    private String rollValue = "";
    private AuthApi api;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        binding = FragmentVerifyBinding.inflate(inflater, container, false);
        api = AuthApi.get(requireContext());
        if (state != null) {
            method = VerificationMethod.valueOf(state.getString(STATE_METHOD, VerificationMethod.HASH.name()));
            hashValue = state.getString(STATE_HASH, "");
            rollValue = state.getString(STATE_ROLL, "");
            binding.institution.setText(state.getString(STATE_INSTITUTION, ""));
        }

        binding.input.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence text, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence text, int start, int before, int count) {
                if (method == VerificationMethod.HASH) hashValue = text.toString();
                else if (method == VerificationMethod.ROLL_NUMBER) rollValue = text.toString();
                binding.inputLayout.setError(null);
                updateActionState();
            }
            @Override public void afterTextChanged(Editable editable) { }
        });
        binding.input.setOnFocusChangeListener((view, focused) -> {
            String value = text().trim();
            if (!focused && method == VerificationMethod.HASH && !value.isEmpty()
                    && !CERTIFICATE_HASH.matcher(value).matches()) {
                binding.inputLayout.setError("Enter 0x followed by 64 hexadecimal characters");
            }
        });

        binding.modes.addOnButtonCheckedListener((group, id, checked) -> {
            if (!checked) return;
            if (id == R.id.modeRoll) setMethod(VerificationMethod.ROLL_NUMBER);
            else if (id == R.id.modeQr) setMethod(VerificationMethod.QR);
            else setMethod(VerificationMethod.HASH);
        });
        binding.verifyButton.setOnClickListener(view -> submit());
        binding.qrCard.setOnClickListener(view -> open("qr"));

        int checkedId = method == VerificationMethod.ROLL_NUMBER ? R.id.modeRoll
                : method == VerificationMethod.QR ? R.id.modeQr : R.id.modeHash;
        binding.modes.check(checkedId);
        renderMethod();
        return binding.getRoot();
    }

    private void setMethod(VerificationMethod next) {
        if (method == next) {
            renderMethod();
            return;
        }
        if (method == VerificationMethod.HASH) hashValue = text();
        else if (method == VerificationMethod.ROLL_NUMBER) rollValue = text();
        method = next;
        binding.inputLayout.setError(null);
        binding.institutionLayout.setError(null);
        renderMethod();
    }

    private void renderMethod() {
        boolean hash = method == VerificationMethod.HASH;
        boolean roll = method == VerificationMethod.ROLL_NUMBER;
        boolean qr = method == VerificationMethod.QR;

        binding.inputLayout.setVisibility(qr ? View.GONE : View.VISIBLE);
        binding.helper.setVisibility(qr ? View.GONE : View.VISIBLE);
        binding.institutionLayout.setVisibility(roll ? View.VISIBLE : View.GONE);
        binding.qrCard.setVisibility(qr ? View.VISIBLE : View.GONE);
        binding.actionBar.setVisibility(qr ? View.GONE : View.VISIBLE);

        if (hash) {
            binding.inputLayout.setHint("Certificate hash");
            binding.input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            binding.input.setTypeface(android.graphics.Typeface.MONOSPACE);
            binding.helper.setText("Paste the 66-character certificate hash.");
            binding.verifyButton.setText("Verify certificate");
            setInputText(hashValue);
        } else if (roll) {
            binding.inputLayout.setHint("Roll number");
            binding.input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
            binding.input.setTypeface(android.graphics.Typeface.DEFAULT);
            binding.helper.setText("Use the roll number exactly as shown on the certificate.");
            binding.verifyButton.setText("Find certificates");
            setInputText(rollValue);
        }
        binding.qrCard.setContentDescription("Scan certificate QR. Use the QR code printed on the credential.");
        updateActionState();
    }

    private void setInputText(String value) {
        if (!value.equals(text())) {
            binding.input.setText(value);
            binding.input.setSelection(value.length());
        }
    }

    private void updateActionState() {
        if (binding == null || method == VerificationMethod.QR) return;
        String value = text().trim();
        binding.verifyButton.setEnabled(method == VerificationMethod.HASH
                ? CERTIFICATE_HASH.matcher(value).matches()
                : !value.isEmpty());
    }

    private void submit() {
        String value = text().trim();
        if (method == VerificationMethod.HASH && !CERTIFICATE_HASH.matcher(value).matches()) {
            binding.inputLayout.setError("Enter 0x followed by 64 hexadecimal characters");
            binding.input.requestFocus();
            return;
        }
        if (method == VerificationMethod.ROLL_NUMBER && value.isEmpty()) {
            binding.inputLayout.setError("Enter a roll number");
            binding.input.requestFocus();
            return;
        }
        if (method == VerificationMethod.HASH) hashValue = value;
        else rollValue = value;
        setLoading(true);
        if (method == VerificationMethod.HASH) {
            api.get("verify/hash/" + ApiData.enc(value), false, data -> {
                JSONObject cert = data.optJSONObject("certificate");
                Certificate certificate = cert == null ? null : ApiData.certificate(withStatus(cert, data.optString("verificationStatus")));
                return new VerificationResult(data.optString("verificationStatus", "NOT_FOUND"), certificate);
            }, new AuthApi.Callback<VerificationResult>() {
                @Override public void onSuccess(VerificationResult result) { if (binding != null) { setLoading(false); openResult(result); } }
                @Override public void onError(ApiException error) { if (binding != null) { setLoading(false); binding.inputLayout.setError(error.getMessage()); } }
            });
        } else {
            String institution = String.valueOf(binding.institution.getText()).trim();
            String path = "verify/roll-number?rollNumber=" + ApiData.enc(value) + (institution.isEmpty() ? "" : "&universityId=" + ApiData.enc(institution));
            api.get(path, false, data -> {
                JSONArray items = data.optJSONArray("items");
                List<String> rows = ApiData.certificateRows(items);
                String rawJson = items == null ? "[]" : items.toString();
                return new RollResult(value, rows, rawJson);
            }, new AuthApi.Callback<RollResult>() {
                @Override public void onSuccess(RollResult result) { if (binding != null) { setLoading(false); openRoll(result); } }
                @Override public void onError(ApiException error) { if (binding != null) { setLoading(false); binding.inputLayout.setError(error.getMessage()); } }
            });
        }
    }

    private String text() {
        return String.valueOf(binding.input.getText());
    }

    private void open(String screen) {
        Bundle args = new Bundle();
        args.putString("screen", screen);
        NavHostFragment.findNavController(this).navigate(R.id.flowFragment, args);
    }

    private void openResult(VerificationResult result) {
        Bundle args = new Bundle();
        String status = result.status == null ? "NOT_FOUND" : result.status;
        args.putString("screen", "REVOKED".equals(status) ? "revoked" : "VALID".equals(status) ? "valid" : "invalid");
        if (result.certificate != null) putCertificate(args, result.certificate);
        NavHostFragment.findNavController(this).navigate(R.id.flowFragment, args);
    }

    private void openRoll(RollResult result) {
        Bundle args = new Bundle();
        args.putString("screen", "roll");
        args.putString("rollNumber", result.roll);
        args.putStringArrayList("rows", new ArrayList<>(result.rows));
        if (result.rawJson != null) args.putString("certificatesJson", result.rawJson);
        NavHostFragment.findNavController(this).navigate(R.id.flowFragment, args);
    }

    private void putCertificate(Bundle args, Certificate c) {
        args.putString("certificateId", c.id);
        args.putString("degree", c.title);
        args.putString("issuer", c.issuer);
        args.putString("studentName", c.student);
        args.putString("rollNumber", c.roll);
        args.putString("grade", c.grade);
        args.putString("passingYear", c.year);
        args.putString("certificateHash", c.hash);
        args.putString("blockNumber", c.blockNumber);
    }

    private void setLoading(boolean loading) {
        binding.verifyButton.setEnabled(!loading);
        binding.verifyButton.setText(loading ? "Checking..." : method == VerificationMethod.ROLL_NUMBER ? "Find certificates" : "Verify certificate");
    }

    private JSONObject withStatus(JSONObject cert, String status) throws Exception {
        cert.put("verificationStatus", status);
        return cert;
    }

    private static final class VerificationResult {
        final String status;
        final Certificate certificate;
        VerificationResult(String status, Certificate certificate) { this.status = status; this.certificate = certificate; }
    }

    private static final class RollResult {
        final String roll;
        final List<String> rows;
        final String rawJson;
        RollResult(String roll, List<String> rows, String rawJson) { this.roll = roll; this.rows = rows; this.rawJson = rawJson; }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (binding != null) {
            if (method == VerificationMethod.HASH) hashValue = text();
            else if (method == VerificationMethod.ROLL_NUMBER) rollValue = text();
            outState.putString(STATE_INSTITUTION, String.valueOf(binding.institution.getText()));
        }
        outState.putString(STATE_METHOD, method.name());
        outState.putString(STATE_HASH, hashValue);
        outState.putString(STATE_ROLL, rollValue);
    }

    @Override public void onDestroyView() { super.onDestroyView(); binding = null; }
}
