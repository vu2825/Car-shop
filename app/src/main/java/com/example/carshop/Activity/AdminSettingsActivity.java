package com.example.carshop.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import com.example.carshop.databinding.ActivityAdminSettingsBinding;
import com.google.firebase.auth.FirebaseAuth;

public class AdminSettingsActivity extends BaseActivity {

    private ActivityAdminSettingsBinding binding;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminSettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        auth = FirebaseAuth.getInstance();

        setupClickListeners();
    }

    private void setupClickListeners() {
        binding.backBtn.setOnClickListener(v -> finish());

        binding.accountBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, AdminAccountInfoActivity.class);
            startActivity(intent);
        });

        binding.notificationsBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, AdminNotificationsActivity.class);
            startActivity(intent);
        });

        // This button now redirects to the main store activity
        binding.storeRedirectBtn.setOnClickListener(v -> {
            navigate(MainActivity.class);
        });

        binding.reviewChartBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, AdminReviewChartActivity.class);
            startActivity(intent);
        });

        binding.logoutBtn.setOnClickListener(v -> {
            auth.signOut();
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        // Bottom navigation
        binding.dashboardBtn.setOnClickListener(v -> navigate(AdminActivity.class));
        binding.listingsBtn.setOnClickListener(v -> navigate(ListingsActivity.class));
        binding.ordersBtn.setOnClickListener(v -> navigate(AdminOrdersActivity.class));
        binding.usersBtn.setOnClickListener(v -> navigate(AdminUsersActivity.class));
        binding.settingsBtn.setOnClickListener(v -> { /* Already here */ });
    }

    private void navigate(Class<?> destination) {
        Intent intent = new Intent(this, destination);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

}
