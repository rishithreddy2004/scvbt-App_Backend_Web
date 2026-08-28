package com.simats.scvbt.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.simats.scvbt.R;
import com.simats.scvbt.databinding.FragmentOnboardingPageBinding;

public class OnboardingPageFragment extends Fragment {
    private FragmentOnboardingPageBinding binding;

    public static OnboardingPageFragment newInstance(int page) {
        OnboardingPageFragment fragment = new OnboardingPageFragment();
        Bundle arguments = new Bundle();
        arguments.putInt("page", page);
        fragment.setArguments(arguments);
        return fragment;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        binding = FragmentOnboardingPageBinding.inflate(inflater, container, false);
        int page = requireArguments().getInt("page");

        String[] labels = {"BUILT FOR TRUST", "VERIFY IN SECONDS", "ISSUE WITH CONFIDENCE"};
        String[] titles = {
                "Certificates that cannot be altered",
                "One scan. A clear answer.",
                "A direct line from issuer to student"
        };
        String[] descriptions = {
                "Each credential is anchored to a blockchain record, creating a permanent proof of authenticity.",
                "Scan the QR code or enter a certificate hash to check validity without signing in.",
                "Universities issue verified digital credentials that students can access and share securely."
        };
        String[] proof = {
                "Tamper-evident blockchain record",
                "Public verification, no account required",
                "Controlled university issuance"
        };
        int[] artwork = {
                R.drawable.ic_onboarding_trust,
                R.drawable.ic_onboarding_qr,
                R.drawable.ic_onboarding_university
        };

        binding.eyebrow.setText(labels[page]);
        binding.art.setImageResource(artwork[page]);
        binding.title.setText(titles[page]);
        binding.body.setText(descriptions[page]);
        binding.proof.setText(proof[page]);
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
