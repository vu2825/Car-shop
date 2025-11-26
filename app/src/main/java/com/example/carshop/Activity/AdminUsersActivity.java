package com.example.carshop.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.carshop.Adapter.AdminUsersAdapter;
import com.example.carshop.Domain.UserProfile;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityAdminUsersBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class AdminUsersActivity extends BaseActivity {
    private ActivityAdminUsersBinding binding;
    private DatabaseReference usersRef;
    private ValueEventListener usersListener;
    private AdminUsersAdapter adapter;
    private final ArrayList<AdminUsersAdapter.UserEntry> allUsers = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminUsersBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        FirebaseAuth auth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            redirectToLogin();
            return;
        }

        usersRef = FirebaseDatabase.getInstance().getReference("users");

        setupToolbar();
        setupBottomNavigation();
        setupRecycler();
        setupSearch();
        listenForUsers();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (usersRef != null && usersListener != null) {
            usersRef.removeEventListener(usersListener);
        }
    }

    private void setupToolbar() {
        binding.backBtn.setOnClickListener(v -> finish());
    }

    private void setupRecycler() {
        adapter = new AdminUsersAdapter((uid, profile) -> {
            Intent intent = new Intent(AdminUsersActivity.this, AdminUserDetailActivity.class);
            intent.putExtra("uid", uid);
            startActivity(intent);
        });
        binding.adminUsersRecycler.setLayoutManager(new LinearLayoutManager(this));
        binding.adminUsersRecycler.setAdapter(adapter);
    }

    private void setupSearch() {
        binding.searchUsersEdt.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                String q = s.toString().trim().toLowerCase();
                ArrayList<AdminUsersAdapter.UserEntry> filtered = new ArrayList<>();
                for (AdminUsersAdapter.UserEntry e : allUsers) {
                    String name = e.profile == null ? "" : e.profile.getFullName();
                    String email = e.profile == null ? "" : e.profile.getEmail();
                    if ((name != null && name.toLowerCase().contains(q)) || (email != null && email.toLowerCase().contains(q))) {
                        filtered.add(e);
                    }
                }
                adapter.setItems(filtered);
                binding.adminUsersEmptyView.setVisibility(filtered.isEmpty() ? android.view.View.VISIBLE : android.view.View.GONE);
            }
        });
    }

    private void setupBottomNavigation() {
        binding.dashboardBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            startActivity(new Intent(this, AdminActivity.class));
            finish();
        });
        binding.listingsBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            startActivity(new Intent(this, ListingsActivity.class));
        });
        binding.ordersBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            startActivity(new Intent(this, AdminOrdersActivity.class));
        });
        binding.usersBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
        });
        binding.settingsBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            Toast.makeText(this, "Settings clicked", Toast.LENGTH_SHORT).show();
        });
    }

    private void listenForUsers() {
        usersListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                allUsers.clear();
                List<AdminUsersAdapter.UserEntry> list = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    UserProfile profile = child.getValue(UserProfile.class);
                    String uid = child.getKey();
                    if (uid != null) {
                        AdminUsersAdapter.UserEntry entry = new AdminUsersAdapter.UserEntry(uid, profile);
                        allUsers.add(entry);
                        list.add(entry);
                    }
                }
                adapter.setItems(list);
                binding.adminUsersEmptyView.setVisibility(list.isEmpty() ? android.view.View.VISIBLE : android.view.View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                binding.adminUsersEmptyView.setVisibility(android.view.View.VISIBLE);
                binding.adminUsersEmptyView.setText("Failed to load users.");
            }
        };
        usersRef.addValueEventListener(usersListener);
    }

    private void redirectToLogin() {
        Intent intent = new Intent(AdminUsersActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}