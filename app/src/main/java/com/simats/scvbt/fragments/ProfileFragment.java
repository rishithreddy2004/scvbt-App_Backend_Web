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
import com.simats.scvbt.adapters.RecordAdapter;
import com.simats.scvbt.databinding.FragmentSimpleDestinationBinding;
import com.simats.scvbt.models.UserRole;
import com.simats.scvbt.network.ApiException;
import com.simats.scvbt.network.AuthApi;
import com.simats.scvbt.utils.SessionManager;
import java.util.Arrays;
import java.util.List;
import org.json.JSONObject;

public class ProfileFragment extends Fragment {
    private FragmentSimpleDestinationBinding binding;
    private List<String> targets;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        binding = FragmentSimpleDestinationBinding.inflate(inflater, container, false);
        UserRole role = SessionManager.role(requireContext());
        binding.eyebrow.setText("ACCOUNT");
        binding.title.setText("Profile");
        binding.identityPanel.setVisibility(View.VISIBLE);
        binding.listTitle.setText("Account and support");
        binding.list.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.list.setHasFixedSize(true);

        List<String> rows;
        if (role == UserRole.UNIVERSITY) {
            binding.subtitle.setText("Institution administration and security");
            binding.identityTitle.setText("Loading account");
            binding.identityDetail.setText("Fetching institution profile");
            binding.identityStatus.setText("...");
            rows = Arrays.asList(
                    "Issuance analytics|Credential issue and verification totals||block",
                    "Bulk issue activity|Validated uploads and batch progress||document",
                    "Revoked certificates|Certificate revocation status and management||history",
                    "Security and settings|Notifications, wallet and access||security",
                    "Help center|Guides and frequently asked questions||help",
                    "About SCVBT|Version and network information||about",
                    "Sign out|End this session on this device||logout");
            targets = Arrays.asList("analytics", "bulk_progress", "revoke", "settings", "faq", "about", "signout");
        } else {
            binding.subtitle.setText("Identity, security and app preferences");
            binding.identityTitle.setText("Loading account");
            binding.identityDetail.setText("Fetching student profile");
            binding.identityStatus.setText("...");
            rows = Arrays.asList(
                    "Credential history|Issuance and verification history||history",
                    "Wallet address|Review your public wallet address||wallet",
                    "Security and settings|Notifications, wallet and access||security",
                    "Notification preferences|Certificate and network activity||notifications",
                    "Help center|Guides and frequently asked questions||help",
                    "About SCVBT|Version and network information||about",
                    "Sign out|End this session on this device||logout");
            targets = Arrays.asList("timeline", "wallet", "settings", "notification_preferences", "faq", "about", "signout");
        }

        binding.list.setAdapter(new RecordAdapter(rows, this::openPosition));
        loadProfile(role);
        return binding.getRoot();
    }

    private void loadProfile(UserRole role) {
        AuthApi.get(requireContext()).get("profile", true, new AuthApi.Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject data) {
                if (binding == null) return;
                JSONObject user = data.optJSONObject("user");
                JSONObject profile = data.optJSONObject("profile");
                if (user == null) user = data;
                if (profile == null) profile = data;
                String name = first(clean(user.optString("fullName", "")), clean(data.optString("fullName", "")));
                if (role == UserRole.UNIVERSITY) name = first(clean(profile.optString("name", "")), name);
                binding.identityTitle.setText(first(name, role == UserRole.UNIVERSITY ? "University account" : "Student account"));
                if (role == UserRole.UNIVERSITY) {
                    String wallet = compact(profile.optString("walletAddress", ""));
                    String location = clean(profile.optString("location", ""));
                    binding.identityDetail.setText(first(wallet, "Wallet not linked") + (location.isEmpty() ? "" : "  |  " + location));
                    binding.identityStatus.setText("ACTIVE");
                } else {
                    String roll = clean(profile.optString("rollNumber", ""));
                    String degree = clean(profile.optString("degree", ""));
                    binding.identityDetail.setText(roll.isEmpty() && degree.isEmpty() ? "Complete your student profile" : first(roll, "Roll number pending") + (degree.isEmpty() ? "" : "  |  " + degree));
                    binding.identityStatus.setText("ACTIVE");
                }
            }
            @Override public void onError(ApiException error) {
                if (binding != null) binding.subtitle.setText("Profile unavailable. " + error.getMessage());
            }
        });
    }

    private void openPosition(int position) {
        String target = targets.get(position);
        if ("signout".equals(target)) {
            binding.list.setEnabled(false);
            AuthApi.get(requireContext()).logout(new AuthApi.Callback<Void>() {
                @Override public void onSuccess(Void value) { returnToAuth(); }
                @Override public void onError(ApiException error) { returnToAuth(); }
            });
        } else if ("wallet".equals(target)) {
            generateWallet();
        } else if (!target.isEmpty()) {
            Bundle args = new Bundle();
            args.putString("feature", target);
            NavHostFragment.findNavController(this).navigate(R.id.featureFragment, args);
        } else {
            android.widget.Toast.makeText(requireContext(), "Wallet address is available after linking a wallet", android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    private void generateWallet() {
        AuthApi.get(requireContext()).post("profile/wallet", AuthApi.json(), true,
                new AuthApi.Callback<JSONObject>() {
            @Override public void onSuccess(JSONObject data) {
                if (binding == null) return;
                String address = data.optString("walletAddress", "");
                boolean fresh = data.optBoolean("generated", false);
                String message = fresh
                        ? "Your Ethereum address has been generated and linked to your account."
                        : "A wallet is already linked to your account.";
                new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                        .setTitle(fresh ? "Wallet generated" : "Wallet already linked")
                        .setMessage(message + "\n\n" + address)
                        .setPositiveButton("OK", null)
                        .show();
                // Refresh the profile card so the new address appears immediately
                UserRole role = SessionManager.role(requireContext());
                loadProfile(role);
            }
            @Override public void onError(ApiException error) {
                if (binding == null) return;
                android.widget.Toast.makeText(requireContext(),
                        "Wallet generation failed: " + error.getMessage(),
                        android.widget.Toast.LENGTH_LONG).show();
            }
        });
    }

    private void returnToAuth() {
        if (!isAdded()) return;
        SessionManager.clear(requireContext());
        startActivity(new Intent(requireContext(), AuthActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
    }

    private String first(String value, String fallback) { return value == null || value.isEmpty() ? fallback : value; }
    private String clean(String value) {
        if (value == null || value.trim().isEmpty() || "null".equalsIgnoreCase(value.trim())) return "";
        return value.trim();
    }
    private String compact(String address) {
        if (address == null || address.length() < 14) return "";
        return address.substring(0, 8) + "..." + address.substring(address.length() - 4);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
