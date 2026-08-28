package com.simats.scvbt.activities;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.simats.scvbt.R;
import com.simats.scvbt.databinding.ActivityMainBinding;
import com.simats.scvbt.models.UserRole;
import com.simats.scvbt.utils.InsetUtils;
import com.simats.scvbt.utils.SessionManager;

public class MainActivity extends AppCompatActivity {
    private static final String EXTRA_PUBLIC_VERIFICATION = "public_verify";
    private ActivityMainBinding binding;

    public static Intent publicVerificationIntent(Context context) {
        return new Intent(context, MainActivity.class)
                .putExtra(EXTRA_PUBLIC_VERIFICATION, true);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        boolean publicEntry = getIntent().getBooleanExtra(EXTRA_PUBLIC_VERIFICATION, false);
        if (!publicEntry && !SessionManager.hasSession(this)) {
            startActivity(new Intent(this, AuthActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            finish();
            return;
        }
        setContentView(binding.getRoot());
        InsetUtils.apply(this, binding.getRoot(), binding.toolbar, binding.bottomNav);

        binding.toolbar.setLogo(null);
        binding.toolbar.setTitle(null);
        binding.bottomNav.setItemActiveIndicatorEnabled(false);
        binding.bottomNav.getMenu().findItem(R.id.nav_issue)
                .setVisible(SessionManager.role(this) == UserRole.UNIVERSITY);

        NavHostFragment host = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.navHost);
        NavController navController = host.getNavController();
        if (publicEntry) {
            getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
                @Override public void handleOnBackPressed() {
                    returnToLogin();
                }
            });
        }
        NavigationUI.setupWithNavController(binding.bottomNav, navController);
        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            int id = destination.getId();
            boolean primary = id == R.id.nav_home
                    || id == R.id.nav_verify
                    || id == R.id.nav_issue
                    || id == R.id.nav_chain
                    || id == R.id.nav_profile;
            boolean showBottomNav = primary && !publicEntry;
            boolean showBack = publicEntry || !primary;
            binding.bottomNav.setVisibility(showBottomNav ? View.VISIBLE : View.GONE);
            binding.toolbar.setMinimumHeight(showBack
                    ? getResources().getDimensionPixelSize(R.dimen.toolbar_height) : 0);
            binding.toolbar.setNavigationIcon(showBack ? getDrawable(R.drawable.ic_arrow_back) : null);
            binding.toolbar.setNavigationContentDescription(showBack ? "Back" : null);
            binding.toolbar.setNavigationOnClickListener(showBack
                    ? view -> {
                        if (publicEntry) returnToLogin();
                        else getOnBackPressedDispatcher().onBackPressed();
                    } : null);
        });

        if (savedInstanceState == null && publicEntry) {
            navController.navigate(R.id.nav_verify);
        }
    }

    private void returnToLogin() {
        finish();
    }
}
