package com.simats.scvbt.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.simats.scvbt.R;
import com.simats.scvbt.activities.AuthActivity;
import com.simats.scvbt.adapters.CertificateAdapter;
import com.simats.scvbt.adapters.RecordAdapter;
import com.simats.scvbt.databinding.FragmentDashboardBinding;
import com.simats.scvbt.models.Certificate;
import com.simats.scvbt.models.UserRole;
import com.simats.scvbt.network.ApiData;
import com.simats.scvbt.network.ApiException;
import com.simats.scvbt.network.AuthApi;
import com.simats.scvbt.utils.SessionManager;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class StudentHomeFragment extends Fragment {
    private FragmentDashboardBinding binding;
    private boolean empty;
    private UserRole role;
    private AuthApi api;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        binding = FragmentDashboardBinding.inflate(inflater, container, false);
        api = AuthApi.get(requireContext());
        role = SessionManager.role(requireContext());
        binding.certificateList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.certificateList.setHasFixedSize(true);
        if (role == UserRole.UNIVERSITY) renderUniversityLoading(); else renderStudentLoading();
        binding.sectionTitle.setOnLongClickListener(view -> {
            if (role == UserRole.STUDENT) {
                empty = !empty;
                renderStudentState();
            }
            return true;
        });
        return binding.getRoot();
    }

    private void renderStudentLoading() {
        binding.summaryPanel.setVisibility(View.VISIBLE);
        binding.quickActions.setVisibility(View.VISIBLE);
        binding.sectionTitle.setVisibility(View.VISIBLE);
        binding.emptyState.getRoot().setVisibility(View.GONE);
        String name = firstName(SessionManager.fullName(requireContext()));
        binding.greeting.setText(name.isEmpty() ? "GOOD AFTERNOON" : "GOOD AFTERNOON, " + name);
        binding.title.setText("Your credentials");
        binding.summaryLabel.setText("VERIFIED CREDENTIALS");
        binding.summaryValue.setText("--");
        binding.summaryDetail.setText("Loading secured credential activity.");
        binding.statsScroller.setVisibility(View.VISIBLE);
        stats("--", "Total", "--", "Verified", "--", "Verifications");
        binding.sectionTitle.setText("Recent credentials");
        binding.sectionAction.setText("VIEW ALL");
        binding.certificateList.setAdapter(new CertificateAdapter(new ArrayList<>(), item -> flow("detail", item.id)));
        binding.quickPrimary.setText("Verify");
        binding.quickPrimary.setIconResource(R.drawable.ic_action_search);
        binding.quickPrimary.setOnClickListener(view -> feature("search"));
        binding.quickSecondary.setText("Activity");
        binding.quickSecondary.setIconResource(R.drawable.ic_action_notification);
        binding.quickSecondary.setOnClickListener(view -> feature("notifications"));
        binding.sectionAction.setOnClickListener(view -> feature("student_credentials"));
        binding.loading.setVisibility(View.VISIBLE);
        renderStudentState();
        api.get("student/dashboard", true, data -> {
            JSONObject summary = data.optJSONObject("summary");
            JSONArray recent = data.optJSONArray("recentCredentials");
            List<Certificate> certificates = ApiData.certificates(recent);
            return new DashboardData(summary, certificates);
        }, new AuthApi.Callback<DashboardData>() {
            @Override public void onSuccess(DashboardData value) {
                if (binding == null) return;
                binding.loading.setVisibility(View.GONE);
                JSONObject s = value.summary;
                int total = s == null ? value.certificates.size() : s.optInt("totalCredentials", value.certificates.size());
                int verified = s == null ? 0 : s.optInt("verifiedCredentials", 0);
                int views = s == null ? 0 : s.optInt("verificationCount", 0);
                binding.summaryValue.setText(verified + " of " + total);
                binding.summaryDetail.setText("Your credentials are secured and independently verifiable.");
                binding.statsScroller.setVisibility(View.VISIBLE);
                stats(String.valueOf(total), "Total", String.valueOf(verified), "Verified", String.valueOf(views), "Verifications");
                empty = value.certificates.isEmpty();
                binding.certificateList.setAdapter(new CertificateAdapter(value.certificates, item -> flow("detail", item.id)));
                renderStudentState();
            }
            @Override public void onError(ApiException error) { showDashboardError(error.getMessage()); }
        });
    }

    private void renderUniversityLoading() {
        binding.summaryPanel.setVisibility(View.VISIBLE);
        binding.quickActions.setVisibility(View.VISIBLE);
        binding.sectionTitle.setVisibility(View.VISIBLE);
        binding.greeting.setText("AUTHORIZED INSTITUTION");
        binding.title.setText("University dashboard");
        binding.summaryLabel.setText("CERTIFICATES ISSUED");
        binding.summaryValue.setText("--");
        binding.summaryDetail.setText("Loading issuance activity.");
        binding.statsScroller.setVisibility(View.VISIBLE);
        stats("--", "Issued", "--", "Revoked", "--", "Verified");
        binding.sectionTitle.setText("Latest issuances");
        binding.sectionAction.setText("VIEW LEDGER");
        binding.certificateList.setAdapter(new RecordAdapter(new ArrayList<>(), position -> flow("detail")));
        binding.quickPrimary.setText("Issue");
        binding.quickPrimary.setIconResource(R.drawable.ic_record_document);
        binding.quickPrimary.setOnClickListener(view -> NavHostFragment.findNavController(this).navigate(R.id.nav_issue));
        binding.quickSecondary.setText("Bulk issue");
        binding.quickSecondary.setIconResource(R.drawable.ic_record_block);
        binding.quickSecondary.setOnClickListener(view -> flow("bulk"));
        binding.sectionAction.setOnClickListener(view -> NavHostFragment.findNavController(this).navigate(R.id.nav_chain));
        binding.emptyState.getRoot().setVisibility(View.GONE);
        binding.certificateList.setVisibility(View.VISIBLE);
        binding.loading.setVisibility(View.VISIBLE);
        api.get("university/dashboard", true, data -> {
            JSONObject summary = data.optJSONObject("summary");
            JSONArray recent = data.optJSONArray("recentIssuances");
            return new DashboardData(summary, ApiData.certificates(recent));
        }, new AuthApi.Callback<DashboardData>() {
            @Override public void onSuccess(DashboardData value) {
                if (binding == null) return;
                binding.loading.setVisibility(View.GONE);
                JSONObject s = value.summary;
                String total = s == null ? String.valueOf(value.certificates.size()) : String.valueOf(s.optInt("total", s.optInt("totalCertificates", value.certificates.size())));
                String confirmed = s == null ? "0" : String.valueOf(s.optInt("confirmed", s.optInt("verified", 0)));
                String revoked = s == null ? "0" : String.valueOf(s.optInt("revoked", 0));
                binding.summaryValue.setText(total);
                binding.summaryDetail.setText(confirmed + " confirmed  |  " + revoked + " revoked");
                stats(total, "Issued", revoked, "Revoked", confirmed, "Confirmed");
                List<String> rows = new ArrayList<>();
                for (Certificate c : value.certificates) {
                    String type = (c.certificateType == null || c.certificateType.isEmpty()) ? "Degree Certificate" : c.certificateType;
                    String title = (c.title == null || c.title.isEmpty() || "Certificate".equalsIgnoreCase(c.title)) ? type : (c.title.equalsIgnoreCase(type) ? c.title : type + " (" + c.title + ")");
                    rows.add(c.student + "|" + title + (c.year != null && !c.year.isEmpty() && !"0".equals(c.year) ? "  •  " + c.year : "") + "|" + c.status.name() + "|document");
                }
                binding.certificateList.setAdapter(new RecordAdapter(rows, position -> flow("detail", value.certificates.get(position).id)));
            }
            @Override public void onError(ApiException error) { showDashboardError(error.getMessage()); }
        });
    }

    private void renderStudentState() {
        binding.certificateList.setVisibility(View.VISIBLE);
        binding.emptyState.getRoot().setVisibility(View.GONE);
        binding.statsScroller.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.sectionAction.setVisibility(empty ? View.GONE : View.VISIBLE);
        if (empty) {
            binding.summaryValue.setText("No certificates yet");
            binding.summaryDetail.setText("Certificates issued by your university will appear here.");
            binding.certificateList.setAdapter(new RecordAdapter(
                    Arrays.asList("No certificates yet|Certificates issued by your university will appear here.|"),
                    null));
        } else {
            binding.sectionAction.setVisibility(View.VISIBLE);
        }
    }

    private void stats(String first, String firstLabel, String second, String secondLabel, String third, String thirdLabel) {
        binding.statCertificates.value.setText(first);
        binding.statCertificates.label.setText(firstLabel);
        binding.statVerified.value.setText(second);
        binding.statVerified.label.setText(secondLabel);
        binding.statViews.value.setText(third);
        binding.statViews.label.setText(thirdLabel);
    }

    private void flow(String screen) {
        flow(screen, null);
    }

    private void flow(String screen, String certificateId) {
        Bundle args = new Bundle();
        args.putString("screen", screen);
        if (certificateId != null && !certificateId.isEmpty()) args.putString("certificateId", certificateId);
        NavHostFragment.findNavController(this).navigate(R.id.flowFragment, args);
    }

    private void feature(String target) {
        Bundle args = new Bundle();
        args.putString("feature", target);
        NavHostFragment.findNavController(this).navigate(R.id.featureFragment, args);
    }

    private void showDashboardError(String message) {
        if (binding == null) return;
        binding.loading.setVisibility(View.GONE);
        binding.summaryPanel.setVisibility(View.GONE);
        binding.quickActions.setVisibility(View.GONE);
        binding.sectionTitle.setVisibility(View.GONE);
        binding.sectionAction.setVisibility(View.GONE);
        binding.certificateList.setVisibility(View.GONE);
        binding.emptyState.getRoot().setVisibility(View.VISIBLE);
        binding.emptyState.icon.setVisibility(View.VISIBLE);
        binding.emptyState.title.setText("Could not load dashboard");
        binding.emptyState.message.setText(message != null && !message.isEmpty() ? message : "An error occurred while loading dashboard.");

        String lowerMessage = message == null ? "" : message.toLowerCase();
        boolean sessionEnded = lowerMessage.contains("session") || lowerMessage.contains("unauthenticated") || lowerMessage.contains("token") || lowerMessage.contains("log in");
        if (sessionEnded) {
            binding.emptyState.action.setText("Sign in again");
            binding.emptyState.action.setVisibility(View.VISIBLE);
            binding.emptyState.action.setOnClickListener(view -> {
                SessionManager.clear(requireContext());
                Intent intent = new Intent(requireContext(), AuthActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
            });
        } else {
            binding.emptyState.action.setText("Retry");
            binding.emptyState.action.setVisibility(View.VISIBLE);
            binding.emptyState.action.setOnClickListener(view -> {
                if (role == UserRole.UNIVERSITY) renderUniversityLoading(); else renderStudentLoading();
            });
        }
    }

    private String firstName(String fullName) {
        if (fullName == null) return "";
        String trimmed = fullName.trim();
        if (trimmed.isEmpty()) return "";
        int space = trimmed.indexOf(' ');
        return space > 0 ? trimmed.substring(0, space) : trimmed;
    }

    private static final class DashboardData {
        final JSONObject summary;
        final List<Certificate> certificates;
        DashboardData(JSONObject summary, List<Certificate> certificates) {
            this.summary = summary;
            this.certificates = certificates;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
