package com.example.carshop.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.example.carshop.R;
import com.example.carshop.databinding.ActivityAdminBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class AdminActivity extends BaseActivity {
    private ActivityAdminBinding binding;
    private FirebaseAuth auth;
    private DatabaseReference carsRef, ordersRef, usersRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        auth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            redirectToLogin();
            return;
        }

        FirebaseDatabase database = FirebaseDatabase.getInstance();
        carsRef = database.getReference("Cars");
        ordersRef = database.getReference("Orders");
        usersRef = database.getReference("users");

        setupBottomNavigation();
        loadStatistics();
    }

    private void setupBottomNavigation() {
        binding.dashboardBtn.setOnClickListener(v -> {
            // Already on this activity
        });

        binding.listingsBtn.setOnClickListener(v -> {
            startActivity(new Intent(this, ListingsActivity.class));
        });

        binding.ordersBtn.setOnClickListener(v -> {
            // TODO: Navigate to Orders activity
            Toast.makeText(this, "Orders clicked", Toast.LENGTH_SHORT).show();
        });

        binding.usersBtn.setOnClickListener(v -> {
            // TODO: Navigate to Users activity
            Toast.makeText(this, "Users clicked", Toast.LENGTH_SHORT).show();
        });

        binding.settingsBtn.setOnClickListener(v -> {
            // TODO: Navigate to Settings activity
            Toast.makeText(this, "Settings clicked", Toast.LENGTH_SHORT).show();
        });
    }

    private void loadStatistics() {
        // Total Cars
        carsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                binding.totalCarsValue.setText(String.valueOf(snapshot.getChildrenCount()));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });

        // New Listings (e.g., in the last 7 days)
        long sevenDaysAgo = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000);
        carsRef.orderByChild("createdAt").startAt(sevenDaysAgo).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                binding.newListingsValue.setText(String.valueOf(snapshot.getChildrenCount()));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });

        // Pending Orders
        ordersRef.orderByChild("status").equalTo("placed").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                binding.pendingOrdersValue.setText(String.valueOf(snapshot.getChildrenCount()));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });

        // Recent User Activity (e.g., new users in the last 7 days)
        usersRef.orderByChild("createdAt").startAt(sevenDaysAgo).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                binding.recentActivityValue.setText(String.valueOf(snapshot.getChildrenCount()));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }

    private void redirectToLogin() {
        Intent intent = new Intent(AdminActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
