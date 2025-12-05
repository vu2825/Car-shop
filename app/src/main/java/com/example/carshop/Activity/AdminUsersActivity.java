package com.example.carshop.Activity;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.carshop.Adapter.AdminUsersAdapter;
import com.example.carshop.Data.NotificationRepository;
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
    private String currentUserRole;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminUsersBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            redirectToLogin();
            return;
        }

        usersRef = FirebaseDatabase.getInstance().getReference("users");

        setupToolbar();
        applyBottomNavigationInsets(binding.adminBottomNav);
        setupBottomNavigation();
        setupRecycler();
        setupSearch();
        setupAddUser();
        setupAddAdmin();
        loadCurrentUserRole();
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
        binding.backBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            
            finish();
        });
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
            Intent intent = new Intent(this, AdminActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        });
        binding.listingsBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            
            Intent intent = new Intent(this, ListingsActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        });
        binding.ordersBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            
            Intent intent = new Intent(this, AdminOrdersActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        });
        binding.usersBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
        });
        binding.settingsBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            
            Intent intent = new Intent(this, AdminSettingsActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        });
    }

    private void setupAddUser() {
        binding.addUserBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            
            showAddUserDialog();
        });
    }

    private void setupAddAdmin() {
        binding.addAdminBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            
            showAddAdminDialog();
        });
    }

    private void loadCurrentUserRole() {
        FirebaseUser u = FirebaseAuth.getInstance().getCurrentUser();
        if (u == null) return;
        FirebaseDatabase.getInstance().getReference("users").child(u.getUid()).child("role")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Object v = snapshot.getValue();
                        currentUserRole = v == null ? null : String.valueOf(v);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                    }
                });
    }

    private void showAddUserDialog() {
        if (currentUserRole != null && !("admin".equalsIgnoreCase(currentUserRole) || "super_admin".equalsIgnoreCase(currentUserRole))) {
            Toast.makeText(this, "Only administrators can add users", Toast.LENGTH_SHORT).show();
            return;
        }

        android.widget.LinearLayout dialogView = new android.widget.LinearLayout(this);
        dialogView.setOrientation(android.widget.LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        dialogView.setPadding(padding, padding, padding, padding);

        android.widget.EditText nameEdt = new android.widget.EditText(this);
        nameEdt.setHint("Full name");
        nameEdt.setTextColor(android.graphics.Color.WHITE);
        dialogView.addView(nameEdt);

        android.widget.EditText emailEdt = new android.widget.EditText(this);
        emailEdt.setHint("Email");
        emailEdt.setInputType(android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        emailEdt.setTextColor(android.graphics.Color.WHITE);
        dialogView.addView(emailEdt);

        android.widget.EditText passwordEdt = new android.widget.EditText(this);
        passwordEdt.setHint("Password");
        passwordEdt.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        passwordEdt.setTextColor(android.graphics.Color.WHITE);
        dialogView.addView(passwordEdt);

        android.widget.EditText phoneEdt = new android.widget.EditText(this);
        phoneEdt.setHint("Phone number (your options)");
        phoneEdt.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        phoneEdt.setTextColor(android.graphics.Color.WHITE);
        dialogView.addView(phoneEdt);

        android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
                .setView(dialogView)
                .setPositiveButton("Add", null)
                .setNegativeButton("Cancel", (d, w) -> d.dismiss())
                .create();
        dialog.setOnShowListener(dlg -> {
            android.widget.Button btn = dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE);
            btn.setTextColor(Color.parseColor("#2196F3"));
            android.widget.Button negativeBtn = dialog.getButton(android.app.AlertDialog.BUTTON_NEGATIVE);
            negativeBtn.setTextColor(getResources().getColor(R.color.red));
            btn.setOnClickListener(v -> {
                String name = nameEdt.getText().toString().trim();
                String email = emailEdt.getText().toString().trim();
                String password = passwordEdt.getText().toString().trim();
                String phone = phoneEdt.getText().toString().trim();

                if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
                    Toast.makeText(AdminUsersActivity.this, "Please enter your name, email and password", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (password.length() < 6) {
                    Toast.makeText(AdminUsersActivity.this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
                    return;
                }

                mAuth.createUserWithEmailAndPassword(email, password)
                        .addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                FirebaseUser newUser = task.getResult().getUser();
                                if (newUser != null) {
                                    NotificationRepository.addNotification("Admin added new user: " + email, "user_added");
                                    UserProfile profile = new UserProfile(name, email, phone, "", "", "");
                                    profile.setRole("user");
                                    usersRef.child(newUser.getUid()).setValue(profile).addOnCompleteListener(dbTask -> {
                                        if (dbTask.isSuccessful()) {
                                            Toast.makeText(AdminUsersActivity.this, "Added user", Toast.LENGTH_SHORT).show();
                                            dialog.dismiss();
                                        } else {
                                            Toast.makeText(AdminUsersActivity.this, "Adding the user to the database failed", Toast.LENGTH_SHORT).show();
                                        }
                                    });
                                }
                            } else {
                                Toast.makeText(AdminUsersActivity.this, "Account creation failed: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                            }
                        });
            });
        });
        dialog.show();
    }

    private void showAddAdminDialog() {
        if (!"super_admin".equalsIgnoreCase(currentUserRole)) {
            Toast.makeText(this, "Only super administrators can add administrators", Toast.LENGTH_SHORT).show();
            return;
        }

        android.widget.LinearLayout dialogView = new android.widget.LinearLayout(this);
        dialogView.setOrientation(android.widget.LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        dialogView.setPadding(padding, padding, padding, padding);

        android.widget.EditText emailEdt = new android.widget.EditText(this);
        emailEdt.setHint("Email of the person granted administrator status");
        emailEdt.setInputType(android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        emailEdt.setTextColor(android.graphics.Color.WHITE);
        dialogView.addView(emailEdt);

        android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
                .setView(dialogView)
                .setPositiveButton("Authorization", null)
                .setNegativeButton("Cancel", (d, w) -> d.dismiss())
                .create();
        dialog.setOnShowListener(dlg -> {
            android.widget.Button btn = dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE);
            btn.setTextColor(Color.parseColor("#2196F3"));
            android.widget.Button negativeBtn = dialog.getButton(android.app.AlertDialog.BUTTON_NEGATIVE);
            negativeBtn.setTextColor(getResources().getColor(R.color.red));
            btn.setOnClickListener(v -> {
                String email = emailEdt.getText().toString().trim();
                if (email.isEmpty()) {
                    Toast.makeText(AdminUsersActivity.this, "Please enter your email", Toast.LENGTH_SHORT).show();
                    return;
                }
                usersRef.orderByChild("email").equalTo(email).addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            for (DataSnapshot child : snapshot.getChildren()) {
                                String foundKey = child.getKey();
                                usersRef.child(foundKey).child("role").setValue("admin").addOnCompleteListener(t -> {
                                    if (t.isSuccessful()) {
                                        Toast.makeText(AdminUsersActivity.this, "Admin rights granted", Toast.LENGTH_SHORT).show();
                                        dialog.dismiss();
                                    } else {
                                        Toast.makeText(AdminUsersActivity.this, "Operation failed", Toast.LENGTH_SHORT).show();
                                    }
                                });
                                return;
                            }
                        } else {
                            Toast.makeText(AdminUsersActivity.this, "User does not exist. Please create user first", Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(AdminUsersActivity.this, "Data access error", Toast.LENGTH_SHORT).show();
                    }
                });
            });
        });
        dialog.show();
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
