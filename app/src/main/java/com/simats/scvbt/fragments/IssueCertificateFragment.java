package com.simats.scvbt.fragments;

import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;
import com.simats.scvbt.R;
import com.simats.scvbt.databinding.FragmentIssueBinding;
import com.simats.scvbt.databinding.LayoutActionCardBinding;
import com.simats.scvbt.models.Certificate;
import com.simats.scvbt.network.ApiData;
import com.simats.scvbt.network.ApiException;
import com.simats.scvbt.network.AuthApi;
import org.json.JSONObject;

public class IssueCertificateFragment extends Fragment {
    private FragmentIssueBinding binding;
    private AuthApi api;

    private String lastFetchedRoll = "";

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        binding = FragmentIssueBinding.inflate(inflater, container, false);
        api = AuthApi.get(requireContext());
        setupField(binding.rollNumber.getRoot(), "Roll number (enter first)",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        setupField(binding.studentName.getRoot(), "Student full name",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);

        binding.rollNumber.input.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus)
                fetchStudentByRoll(value(binding.rollNumber.getRoot()));
        });
        binding.rollNumber.input.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            public void afterTextChanged(android.text.Editable s) {
                String roll = s.toString().trim();
                if (roll.length() >= 4) {
                    fetchStudentByRoll(roll);
                } else {
                    lastFetchedRoll = "";
                    binding.studentName.input.setText("");
                    binding.programme.input.setText("");
                }
            }
        });

        setupField(binding.certificateType.getRoot(), "Certificate type", InputType.TYPE_NULL);
        binding.certificateType.input.setFocusable(false);
        binding.certificateType.input.setClickable(true);
        binding.certificateType.input.setText("Degree Certificate");
        binding.certificateType.input.setOnClickListener(v -> showCertificateTypePicker());

        setupField(binding.programme.getRoot(), "Certification Name",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        setupField(binding.institution.getRoot(), "Issuing institution",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        binding.institution.input.setEnabled(false);
        binding.institution.input.setFocusable(false);
        binding.institution.input.setText("Loading institution profile...");
        setupField(binding.grade.getRoot(), "Grade / CGPA", InputType.TYPE_CLASS_TEXT);
        setupField(binding.year.getRoot(), "Year of passing (e.g. 2026)", InputType.TYPE_CLASS_NUMBER);
        binding.year.input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);

        bind(binding.bulkCard, "Bulk issuance", "Import and validate a student file", v -> flow("bulk"));
        bind(binding.revokeCard, "Certificate management", "Revoked certificates and management",
                v -> feature("revoke"));
        bind(binding.analyticsCard, "Issuance history", "View all issued certificates and history",
                v -> feature("analytics"));
        binding.reviewButton.setOnClickListener(v -> validateAndReview());
        loadInstitutionProfile();
        return binding.getRoot();
    }

    private void fetchStudentByRoll(String roll) {
        if (roll.isEmpty() || roll.equals(lastFetchedRoll))
            return;
        lastFetchedRoll = roll;
        api.get("university/students/lookup?rollNumber=" + ApiData.enc(roll), true, new AuthApi.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                if (binding == null)
                    return;
                if (data != null && data.optBoolean("found", false)) {
                    String name = ApiData.text(data, "studentName", "");
                    String degree = ApiData.text(data, "degree", ApiData.text(data, "programme", ""));
                    if (!name.isEmpty()) {
                        binding.studentName.input.setText(name);
                        binding.studentName.getRoot().setError(null);
                    }
                    if (!degree.isEmpty()) {
                        binding.programme.input.setText(degree);
                        binding.programme.getRoot().setError(null);
                    }
                    if (!name.isEmpty()) {
                        android.widget.Toast.makeText(requireContext(), "✨ Student found: " + name,
                                android.widget.Toast.LENGTH_SHORT).show();
                    }
                } else {
                    binding.studentName.input.setText("");
                    binding.programme.input.setText("");
                }
            }

            @Override
            public void onError(ApiException error) {
                if (binding == null)
                    return;
                binding.studentName.input.setText("");
                binding.programme.input.setText("");
            }
        });
    }

    private void setupField(TextInputLayout layout, String hint, int inputType) {
        layout.setHint(hint);
        if (layout.getEditText() != null)
            layout.getEditText().setInputType(inputType);
    }

    private void showCertificateTypePicker() {
        String[] types = {
                "Degree Certificate",
                "Provisional Certificate",
                "Course Completion Certificate",
                "Semester / Academic Certificate"
        };
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Select Certificate Type")
                .setItems(types, (dialog, which) -> binding.certificateType.input.setText(types[which]))
                .show();
    }

    private void validateAndReview() {
        TextInputLayout[] required = { binding.studentName.getRoot(), binding.rollNumber.getRoot(),
                binding.certificateType.getRoot(), binding.programme.getRoot(), binding.grade.getRoot(),
                binding.year.getRoot() };
        boolean valid = true;
        for (TextInputLayout field : required) {
            boolean empty = field.getEditText() == null || field.getEditText().getText() == null
                    || field.getEditText().getText().toString().trim().isEmpty();
            field.setError(empty ? "Required" : null);
            valid &= !empty;
        }
        if (!valid) {
            android.widget.Toast
                    .makeText(requireContext(), "Please fill in all required fields", android.widget.Toast.LENGTH_SHORT)
                    .show();
            return;
        }
        int year;
        try {
            year = Integer.parseInt(value(binding.year.getRoot()));
        } catch (NumberFormatException exception) {
            binding.year.getRoot().setError("Enter a valid year");
            return;
        }
        binding.reviewButton.setEnabled(false);
        binding.reviewButton.setText("Creating hash...");
        api.post("university/certificates", AuthApi.json(
                "studentName", value(binding.studentName.getRoot()),
                "rollNumber", value(binding.rollNumber.getRoot()),
                "certificateType", value(binding.certificateType.getRoot()),
                "degree", value(binding.programme.getRoot()),
                "programme", value(binding.programme.getRoot()),
                "grade", value(binding.grade.getRoot()),
                "passingYear", year), true, ApiData::certificate, new AuthApi.Callback<Certificate>() {
                    @Override
                    public void onSuccess(Certificate c) {
                        if (binding == null)
                            return;
                        binding.reviewButton.setEnabled(true);
                        binding.reviewButton.setText("Review Certificate");
                        Bundle args = new Bundle();
                        args.putString("screen", "review");
                        args.putString("certificateId", c.id);
                        args.putString("studentName", c.student);
                        args.putString("rollNumber", c.roll);
                        args.putString("degree", c.title);
                        args.putString("issuer", c.issuer);
                        args.putString("grade", c.grade);
                        args.putString("passingYear", c.year);
                        args.putString("certificateHash", c.hash);
                        NavHostFragment.findNavController(IssueCertificateFragment.this).navigate(R.id.flowFragment,
                                args);
                    }

                    @Override
                    public void onError(ApiException error) {
                        if (binding == null)
                            return;
                        binding.reviewButton.setEnabled(true);
                        binding.reviewButton.setText("Review Certificate");
                        android.widget.Toast
                                .makeText(requireContext(), error.getMessage(), android.widget.Toast.LENGTH_LONG)
                                .show();
                    }
                });
    }

    private String value(TextInputLayout layout) {
        return layout.getEditText() == null ? "" : layout.getEditText().getText().toString().trim();
    }

    private void bind(LayoutActionCardBinding card, String title, String body, View.OnClickListener listener) {
        card.title.setText(title);
        card.message.setText(body);
        card.getRoot().setOnClickListener(listener);
    }

    private void loadInstitutionProfile() {
        api.get("profile", true, new AuthApi.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                if (binding == null)
                    return;
                binding.institution.input
                        .setText(ApiData.text(data, "name", ApiData.text(data, "fullName", "Institution profile")));
            }

            @Override
            public void onError(ApiException error) {
                if (binding == null)
                    return;
                binding.institution.input.setText("Institution comes from your account profile");
            }
        });
    }

    private void flow(String screen) {
        navigate(R.id.flowFragment, "screen", screen);
    }

    private void feature(String feature) {
        navigate(R.id.featureFragment, "feature", feature);
    }

    private void navigate(int destination, String key, String value) {
        Bundle args = new Bundle();
        args.putString(key, value);
        NavHostFragment.findNavController(this).navigate(destination, args);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
