package com.example.carshop.Activity;

import android.os.Bundle;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;

import androidx.annotation.NonNull;

import com.bumptech.glide.Glide;
import com.example.carshop.Domain.UserProfile;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityAdminUserDetailBinding;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class AdminUserDetailActivity extends BaseActivity {
    private ActivityAdminUserDetailBinding binding;
    private String uid;
    private DatabaseReference userRef;
    private String currentUserRole;
    private String targetRole;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminUserDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        uid = getIntent().getStringExtra("uid");
        userRef = FirebaseDatabase.getInstance().getReference("users").child(uid);

        setupToolbar();
        loadCurrentUserRole();
        loadUserDetail();
        setupAdminActions();
    }

    private void setupToolbar() {
        binding.backBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            finish();
        });
    }

    private void loadUserDetail() {
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                UserProfile profile = snapshot.getValue(UserProfile.class);
                if (profile != null) {
                    binding.detailName.setText(profile.getFullName());
                    binding.detailEmail.setText(profile.getEmail());
                    binding.detailPhone.setText(profile.getPhoneNumber());
                    binding.detailGender.setText(profile.getGender());
                    binding.detailDob.setText(profile.getDob());
                    binding.detailLocation.setText(profile.getLocation());
                    targetRole = profile.getRole();
                    binding.detailRole.setText(targetRole != null ? targetRole : "user");
                    String pic = profile.getProfilePictureUrl();
                    if (pic != null && !pic.isEmpty()) {
                        Glide.with(binding.detailAvatar.getContext()).load(pic).into(binding.detailAvatar);
                    } else {
                        binding.detailAvatar.setImageResource(R.drawable.user);
                    }
                    updateAdminActionsVisibility();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }

    private void loadCurrentUserRole() {
        com.google.firebase.auth.FirebaseUser u = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
        if (u == null) return;
        FirebaseDatabase.getInstance().getReference("users").child(u.getUid()).child("role")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Object v = snapshot.getValue();
                        currentUserRole = v == null ? null : String.valueOf(v);
                        updateAdminActionsVisibility();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                    }
                });
    }

    private void setupAdminActions() {
        binding.grantAdminBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            if (!isSuperAdmin()) return;
            if ("super_admin".equalsIgnoreCase(getSafe(targetRole))) {
                return;
            }
            FirebaseDatabase.getInstance().getReference("users").child(uid).child("role").setValue("admin").addOnCompleteListener(t -> {
                if (t.isSuccessful()) {
                    targetRole = "admin";
                    binding.detailRole.setText("admin");
                    android.widget.Toast.makeText(this, "Granted administrator rights", android.widget.Toast.LENGTH_SHORT).show();
                } else {
                    android.widget.Toast.makeText(this, "Operation failed", android.widget.Toast.LENGTH_SHORT).show();
                }
            });
        });

        binding.revokeAdminBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            if (!isSuperAdmin()) return;
            if ("super_admin".equalsIgnoreCase(getSafe(targetRole))) {
                return;
            }
            FirebaseDatabase.getInstance().getReference("users").child(uid).child("role").setValue("user").addOnCompleteListener(t -> {
                if (t.isSuccessful()) {
                    targetRole = "user";
                    binding.detailRole.setText("user");
                    android.widget.Toast.makeText(this, "Granted administrator rights", android.widget.Toast.LENGTH_SHORT).show();
                } else {
                    android.widget.Toast.makeText(this, "Operation failed", android.widget.Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void updateAdminActionsVisibility() {
        boolean visible = isSuperAdmin();
        if (binding.adminActions != null) {
            binding.adminActions.setVisibility(visible ? android.view.View.VISIBLE : android.view.View.GONE);
        }
    }

    private boolean isSuperAdmin() {
        return "super_admin".equalsIgnoreCase(getSafe(currentUserRole));
    }

    private String getSafe(String s) { return s == null ? "" : s; }
}
