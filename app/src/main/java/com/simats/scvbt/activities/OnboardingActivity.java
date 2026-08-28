package com.simats.scvbt.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.simats.scvbt.R;
import com.simats.scvbt.adapters.OnboardingAdapter;
import com.simats.scvbt.databinding.ActivityOnboardingBinding;
import com.simats.scvbt.utils.InsetUtils;
import com.simats.scvbt.utils.SessionManager;

public class OnboardingActivity extends AppCompatActivity {
    private ActivityOnboardingBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityOnboardingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        InsetUtils.applyRoot(this, binding.getRoot());

        binding.pager.setAdapter(new OnboardingAdapter(this));
        binding.pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                boolean isLastPage = position == 2;
                binding.nextButton.setText(isLastPage ? "Get started" : "Continue");
                binding.skipButton.setVisibility(isLastPage ? View.INVISIBLE : View.VISIBLE);
                updateIndicator(position);
                binding.pager.announceForAccessibility("Page " + (position + 1) + " of 3");
            }
        });

        binding.nextButton.setOnClickListener(view -> {
            int page = binding.pager.getCurrentItem();
            if (page < 2) {
                binding.pager.setCurrentItem(page + 1, true);
            } else {
                openAuth();
            }
        });
        binding.skipButton.setOnClickListener(view -> openAuth());
    }

    private void updateIndicator(int position) {
        View[] dots = {binding.dotOne, binding.dotTwo, binding.dotThree};
        for (int index = 0; index < dots.length; index++) {
            boolean selected = index == position;
            dots[index].getLayoutParams().width = getResources().getDimensionPixelSize(
                    selected ? R.dimen.onboarding_indicator_active_width : R.dimen.onboarding_indicator_size);
            dots[index].setBackgroundResource(selected
                    ? R.drawable.bg_onboarding_indicator_active
                    : R.drawable.bg_onboarding_indicator_inactive);
            dots[index].requestLayout();
        }
        binding.indicator.setContentDescription("Onboarding page " + (position + 1) + " of 3");
    }

    private void openAuth() {
        SessionManager.setOnboardingComplete(this);
        startActivity(new Intent(this, AuthActivity.class));
        finish();
    }
}
