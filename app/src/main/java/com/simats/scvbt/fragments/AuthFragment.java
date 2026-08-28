package com.simats.scvbt.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.simats.scvbt.R;
import com.simats.scvbt.activities.MainActivity;
import com.simats.scvbt.databinding.FragmentAuthBinding;
import com.simats.scvbt.models.UserRole;
import com.simats.scvbt.network.ApiException;
import com.simats.scvbt.network.AuthApi;
import com.simats.scvbt.network.AuthSession;
import com.simats.scvbt.utils.SessionManager;
import com.simats.scvbt.utils.ValidationUtils;

import java.util.Map;

public class AuthFragment extends Fragment {
    private static final String STATE_MODE = "mode";
    private static final String STATE_EMAIL = "pending_email";
    private static final String STATE_RESET_TOKEN = "reset_token";

    private FragmentAuthBinding binding;
    private AuthApi authApi;
    private Mode mode = Mode.LOGIN;
    private String pendingEmail;
    private String resetToken;
    private boolean loading;

    private enum Mode { LOGIN, REGISTER, VERIFY_EMAIL, FORGOT_PASSWORD, RESET_OTP, RESET_PASSWORD }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        binding = FragmentAuthBinding.inflate(inflater, container, false);
        authApi = AuthApi.get(requireContext());
        binding.roleInput.setAdapter(new ArrayAdapter<>(requireContext(), R.layout.item_role_option,
                new String[]{"Student", "University"}));
        binding.roleInput.setOnClickListener(view -> binding.roleInput.showDropDown());
        binding.roleInput.setOnItemClickListener((parent, view, position, id) -> updateStudentRegistrationFields());
        binding.primaryButton.setOnClickListener(view -> submit());
        binding.textButton.setOnClickListener(view -> textAction());
        binding.forgotPasswordButton.setOnClickListener(view -> show(Mode.FORGOT_PASSWORD));
        binding.publicVerifyButton.setOnClickListener(view -> requireActivity()
                .startActivity(MainActivity.publicVerificationIntent(requireContext())));
        configureOtpInputs();
        if (state != null) {
            try { mode = Mode.valueOf(state.getString(STATE_MODE, Mode.LOGIN.name())); }
            catch (IllegalArgumentException ignored) { mode = Mode.LOGIN; }
            pendingEmail = state.getString(STATE_EMAIL);
            resetToken = state.getString(STATE_RESET_TOKEN);
        }
        show(mode);
        return binding.getRoot();
    }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        requireActivity().getOnBackPressedDispatcher().addCallback(getViewLifecycleOwner(), new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (mode == Mode.LOGIN) requireActivity().finish();
                else show(Mode.LOGIN);
            }
        });
    }

    @Override public void onSaveInstanceState(@NonNull Bundle out) {
        out.putString(STATE_MODE, mode.name());
        out.putString(STATE_EMAIL, pendingEmail);
        out.putString(STATE_RESET_TOKEN, resetToken);
        super.onSaveInstanceState(out);
    }

    private void show(Mode next) {
        mode = next;
        clearErrors();
        boolean form = next == Mode.LOGIN || next == Mode.REGISTER || next == Mode.FORGOT_PASSWORD || next == Mode.RESET_PASSWORD;
        binding.form.setVisibility(form ? View.VISIBLE : View.GONE);
        binding.walletList.setVisibility(View.GONE);
        binding.otpScroller.setVisibility(next == Mode.VERIFY_EMAIL || next == Mode.RESET_OTP ? View.VISIBLE : View.GONE);
        binding.nameLayout.setVisibility(next == Mode.REGISTER ? View.VISIBLE : View.GONE);
        binding.roleLayout.setVisibility(next == Mode.REGISTER ? View.VISIBLE : View.GONE);
        updateStudentRegistrationFields();
        binding.emailLayout.setVisibility(next != Mode.RESET_PASSWORD ? View.VISIBLE : View.GONE);
        binding.passwordLayout.setVisibility(next == Mode.LOGIN || next == Mode.REGISTER || next == Mode.RESET_PASSWORD ? View.VISIBLE : View.GONE);
        binding.confirmLayout.setVisibility(next == Mode.REGISTER || next == Mode.RESET_PASSWORD ? View.VISIBLE : View.GONE);
        binding.forgotPasswordButton.setVisibility(next == Mode.LOGIN ? View.VISIBLE : View.GONE);
        boolean login = next == Mode.LOGIN;
        binding.publicVerifyButton.setVisibility(login ? View.VISIBLE : View.GONE);
        binding.supportText.setVisibility(login ? View.VISIBLE : View.GONE);
        binding.divider.setVisibility(login ? View.VISIBLE : View.GONE);
        binding.secondaryButton.setVisibility(View.GONE);

        if (next == Mode.LOGIN) {
            copy("ACCOUNT ACCESS", "Welcome back", "Sign in to access your SCVBT account and credential services.", "Sign in securely", "New to SCVBT? Create account");
        } else if (next == Mode.REGISTER) {
            copy("CREATE ACCOUNT", "Start with verified credentials", "Create a Student or University account using your official email address.", "Create account", "Already registered? Sign in");
        } else if (next == Mode.VERIFY_EMAIL) {
            copy("EMAIL VERIFICATION", "Check your inbox", "Enter the 6-digit code sent to " + maskedEmail() + ".", "Verify email", "Send a new code");
        } else if (next == Mode.FORGOT_PASSWORD) {
            copy("PASSWORD RECOVERY", "Reset your password", "Enter your account email and we will send a short-lived reset code.", "Send reset code", "Return to sign in");
        } else if (next == Mode.RESET_OTP) {
            copy("PASSWORD RECOVERY", "Enter reset code", "Enter the 6-digit code sent to " + maskedEmail() + ".", "Continue", "Send a new code");
        } else {
            copy("PASSWORD RECOVERY", "Choose a new password", "Use between 8 and 128 characters. All existing sessions will be signed out.", "Reset password", "Cancel and return to sign in");
        }
        updateStudentRegistrationFields();
        setLoading(false);
    }

    private void copy(String eyebrow, String title, String subtitle, String primary, String text) {
        binding.modeLabel.setText(eyebrow); binding.title.setText(title); binding.subtitle.setText(subtitle);
        binding.primaryButton.setText(primary); binding.textButton.setText(text);
    }

    private void textAction() {
        if (loading) return;
        if (mode == Mode.LOGIN) show(Mode.REGISTER);
        else if (mode == Mode.VERIFY_EMAIL) resendVerification();
        else if (mode == Mode.RESET_OTP) sendResetCode();
        else show(Mode.LOGIN);
    }

    private void submit() {
        if (loading) return;
        clearErrors();
        if (mode == Mode.LOGIN) login();
        else if (mode == Mode.REGISTER) register();
        else if (mode == Mode.VERIFY_EMAIL) verifyEmail();
        else if (mode == Mode.FORGOT_PASSWORD) sendResetCode();
        else if (mode == Mode.RESET_OTP) verifyResetOtp();
        else resetPassword();
    }

    private void register() {
        String name = text(binding.nameInput), email = text(binding.emailInput), password = text(binding.passwordInput);
        String confirm = text(binding.confirmInput), selectedRole = text(binding.roleInput);
        String rollNumber = text(binding.rollNumberInput), degree = text(binding.studentDegreeInput);
        String institutionCode = text(binding.institutionCodeInput), location = text(binding.locationInput);
        boolean valid = validateEmail(email) & validatePassword(password);
        UserRole role = "University".equals(selectedRole) ? UserRole.UNIVERSITY : "Student".equals(selectedRole) ? UserRole.STUDENT : null;
        if (name.trim().length() < 2) { binding.nameLayout.setError(role == UserRole.UNIVERSITY ? "Enter institution name" : "Enter your full name"); valid = false; }
        if (role == null) { binding.roleLayout.setError("Choose Student or University"); valid = false; }
        if (role == UserRole.STUDENT) {
            if (rollNumber.trim().isEmpty() || rollNumber.trim().length() > 64) { binding.rollNumberLayout.setError("Enter your roll number"); valid = false; }
            if (degree.trim().isEmpty() || degree.trim().length() > 180) { binding.studentDegreeLayout.setError("Enter your degree or programme"); valid = false; }
        } else if (role == UserRole.UNIVERSITY) {
            if (institutionCode.trim().length() > 64) { binding.institutionCodeLayout.setError("Use 64 characters or fewer"); valid = false; }
            if (location.trim().length() > 180) { binding.locationLayout.setError("Use 180 characters or fewer"); valid = false; }
        }
        if (!password.equals(confirm)) { binding.confirmLayout.setError("Passwords do not match"); valid = false; }
        if (!valid) return;
        pendingEmail = email.trim().toLowerCase(); setLoading(true);
        authApi.register(name.trim(), pendingEmail, password, confirm, role, rollNumber.trim(), degree.trim(),
                institutionCode.trim(), location.trim(), callback(emailResult -> {
            pendingEmail = emailResult; clearPasswords(); show(Mode.VERIFY_EMAIL);
        }));
    }

    private void login() {
        String email = text(binding.emailInput), password = text(binding.passwordInput);
        if (!(validateEmail(email) & validatePassword(password))) return;
        pendingEmail = email.trim().toLowerCase(); setLoading(true);
        authApi.login(pendingEmail, password, callback(session -> {
            SessionManager.save(requireContext(), session);
            Intent intent = new Intent(requireContext(), MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        }));
    }

    private void verifyEmail() {
        String otp = otp(); if (otp.length() != 6) { showError("Enter all six digits."); return; }
        setLoading(true); authApi.verifyEmail(pendingEmail, otp, callback(value -> {
            clearOtp(); show(Mode.LOGIN); binding.emailInput.setText(pendingEmail);
            Toast.makeText(requireContext(), "Email verified. Sign in to continue.", Toast.LENGTH_LONG).show();
        }));
    }

    private void resendVerification() {
        if (pendingEmail == null) { show(Mode.LOGIN); return; }
        setLoading(true); authApi.resendEmailOtp(pendingEmail, callback(value -> {
            clearOtp(); setLoading(false); Toast.makeText(requireContext(), "If verification is required, a new code was sent.", Toast.LENGTH_LONG).show();
        }));
    }

    private void sendResetCode() {
        if (mode == Mode.FORGOT_PASSWORD) {
            String email = text(binding.emailInput); if (!validateEmail(email)) return;
            pendingEmail = email.trim().toLowerCase();
        }
        if (pendingEmail == null) { show(Mode.FORGOT_PASSWORD); return; }
        setLoading(true); authApi.forgotPassword(pendingEmail, callback(value -> {
            clearOtp(); show(Mode.RESET_OTP);
            Toast.makeText(requireContext(), "If an account exists, a reset code was sent.", Toast.LENGTH_LONG).show();
        }));
    }

    private void verifyResetOtp() {
        String otp = otp(); if (otp.length() != 6) { showError("Enter all six digits."); return; }
        setLoading(true); authApi.verifyResetOtp(pendingEmail, otp, callback(token -> {
            resetToken = token; clearOtp(); clearPasswords(); show(Mode.RESET_PASSWORD);
        }));
    }

    private void resetPassword() {
        String password = text(binding.passwordInput), confirm = text(binding.confirmInput);
        boolean valid = validatePassword(password);
        if (!password.equals(confirm)) { binding.confirmLayout.setError("Passwords do not match"); valid = false; }
        if (!valid || resetToken == null) return;
        setLoading(true); authApi.resetPassword(resetToken, password, confirm, callback(value -> {
            resetToken = null; clearPasswords(); show(Mode.LOGIN); binding.emailInput.setText(pendingEmail);
            Toast.makeText(requireContext(), "Password reset. Sign in with your new password.", Toast.LENGTH_LONG).show();
        }));
    }

    private <T> AuthApi.Callback<T> callback(Success<T> success) {
        return new AuthApi.Callback<T>() {
            @Override public void onSuccess(T value) { if (binding != null) success.run(value); }
            @Override public void onError(ApiException error) { if (binding != null) { setLoading(false); applyError(error); } }
        };
    }

    private void applyError(ApiException error) {
        if (mode == Mode.REGISTER && error.status() == 503 && pendingEmail != null) {
            show(Mode.VERIFY_EMAIL);
            showError("Your account was created, but email delivery failed. Request a new code to continue.");
            return;
        }
        Map<String, String> fields = error.errors();
        if (fields.containsKey("email")) binding.emailLayout.setError(fields.get("email"));
        if (fields.containsKey("fullName")) binding.nameLayout.setError(fields.get("fullName"));
        if (fields.containsKey("role")) binding.roleLayout.setError(fields.get("role"));
        if (fields.containsKey("rollNumber")) binding.rollNumberLayout.setError(fields.get("rollNumber"));
        if (fields.containsKey("degree")) binding.studentDegreeLayout.setError(fields.get("degree"));
        if (fields.containsKey("institutionName")) binding.nameLayout.setError(fields.get("institutionName"));
        if (fields.containsKey("institutionCode")) binding.institutionCodeLayout.setError(fields.get("institutionCode"));
        if (fields.containsKey("location")) binding.locationLayout.setError(fields.get("location"));
        if (fields.containsKey("password") || fields.containsKey("newPassword")) binding.passwordLayout.setError(fields.containsKey("password") ? fields.get("password") : fields.get("newPassword"));
        if (fields.containsKey("confirmPassword")) binding.confirmLayout.setError(fields.get("confirmPassword"));
        if (mode == Mode.LOGIN && error.status() == 401 && error.getMessage().toLowerCase().contains("verify your email")) {
            show(Mode.VERIFY_EMAIL);
            showError("Verify your email before signing in.");
            return;
        }
        showError(fields.isEmpty() ? error.getMessage() : "Check the highlighted fields and try again.");
    }

    private void setLoading(boolean value) {
        loading = value; binding.progress.setVisibility(value ? View.VISIBLE : View.GONE);
        binding.primaryButton.setEnabled(!value); binding.secondaryButton.setEnabled(!value);
        binding.textButton.setEnabled(!value); binding.forgotPasswordButton.setEnabled(!value);
    }
    private void showError(String message) { binding.requestError.setText(message); binding.requestError.setVisibility(View.VISIBLE); }
    private void clearErrors() {
        binding.requestError.setVisibility(View.GONE); binding.emailLayout.setError(null); binding.passwordLayout.setError(null);
        binding.confirmLayout.setError(null); binding.nameLayout.setError(null); binding.roleLayout.setError(null);
        binding.rollNumberLayout.setError(null); binding.studentDegreeLayout.setError(null);
        binding.institutionCodeLayout.setError(null); binding.locationLayout.setError(null);
    }
    private boolean validateEmail(String value) { boolean valid = ValidationUtils.email(value); binding.emailLayout.setError(valid ? null : "Enter a valid email address"); return valid; }
    private boolean validatePassword(String value) { boolean valid = value.length() >= 8 && value.length() <= 128; binding.passwordLayout.setError(valid ? null : "Use between 8 and 128 characters"); return valid; }
    private String maskedEmail() { if (pendingEmail == null) return "your email"; int at = pendingEmail.indexOf('@'); return at < 2 ? pendingEmail : pendingEmail.substring(0, 2) + "***" + pendingEmail.substring(at); }
    private static String text(EditText input) { return String.valueOf(input.getText()); }
    private String otp() { return text(binding.otp1)+text(binding.otp2)+text(binding.otp3)+text(binding.otp4)+text(binding.otp5)+text(binding.otp6); }
    private void clearOtp() { for (EditText cell : otpCells()) cell.setText(""); }
    private void clearPasswords() { binding.passwordInput.setText(""); binding.confirmInput.setText(""); }
    private EditText[] otpCells() { return new EditText[]{binding.otp1,binding.otp2,binding.otp3,binding.otp4,binding.otp5,binding.otp6}; }
    private void configureOtpInputs() {
        EditText[] cells = otpCells();
        for (int index=0; index<cells.length; index++) {
            final int position=index; cells[index].setImeOptions(index==5?EditorInfo.IME_ACTION_DONE:EditorInfo.IME_ACTION_NEXT);
            cells[index].addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
                public void onTextChanged(CharSequence s,int start,int before,int count) { if(s.length()==1&&position<5)cells[position+1].requestFocus(); }
                public void afterTextChanged(Editable editable) {}
            });
        }
    }
    private void updateStudentRegistrationFields() {
        if (binding == null) return;
        boolean student = mode == Mode.REGISTER && "Student".equals(text(binding.roleInput));
        boolean university = mode == Mode.REGISTER && "University".equals(text(binding.roleInput));
        if (mode == Mode.REGISTER) {
            binding.nameLayout.setHint(university ? "Institution name" : "Full name");
            binding.subtitle.setText(university
                    ? "Create a University account using official institution details. Wallet authorization is completed later."
                    : "Create a Student or University account using your official email address.");
        }
        binding.rollNumberLayout.setVisibility(student ? View.VISIBLE : View.GONE);
        binding.studentDegreeLayout.setVisibility(student ? View.VISIBLE : View.GONE);
        binding.institutionCodeLayout.setVisibility(university ? View.VISIBLE : View.GONE);
        binding.locationLayout.setVisibility(university ? View.VISIBLE : View.GONE);
        if (!student) {
            binding.rollNumberLayout.setError(null); binding.studentDegreeLayout.setError(null);
            binding.rollNumberInput.setText(""); binding.studentDegreeInput.setText("");
        }
        if (!university) {
            binding.institutionCodeLayout.setError(null); binding.locationLayout.setError(null);
            binding.institutionCodeInput.setText(""); binding.locationInput.setText("");
        }
    }
    private interface Success<T> { void run(T value); }
    @Override public void onDestroyView() { super.onDestroyView(); binding = null; }
}
