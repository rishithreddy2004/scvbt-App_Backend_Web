package com.simats.scvbt.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.simats.scvbt.databinding.ActivitySplashBinding;
import com.simats.scvbt.utils.InsetUtils;
import com.simats.scvbt.utils.SessionManager;

public class SplashActivity extends AppCompatActivity {
    private ActivitySplashBinding binding;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); binding=ActivitySplashBinding.inflate(getLayoutInflater()); setContentView(binding.getRoot());
        InsetUtils.applyRoot(this,binding.getRoot()); binding.logo.setAlpha(0f); binding.logo.setScaleX(.92f); binding.logo.setScaleY(.92f);
        binding.logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(320).start();
        new Handler(Looper.getMainLooper()).postDelayed(this::route,1100);
    }
    private void route() {
        Class<?> target = SessionManager.hasSession(this) ? MainActivity.class
                : SessionManager.onboardingComplete(this) ? AuthActivity.class : OnboardingActivity.class;
        startActivity(new Intent(this,target)); finish();
    }
}
