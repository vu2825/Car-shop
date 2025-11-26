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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminUserDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        uid = getIntent().getStringExtra("uid");
        userRef = FirebaseDatabase.getInstance().getReference("users").child(uid);

        setupToolbar();
        loadUserDetail();
    }

    private void setupToolbar() {
        binding.backBtn.setOnClickListener(v -> finish());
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
                    String pic = profile.getProfilePictureUrl();
                    if (pic != null && !pic.isEmpty()) {
                        Glide.with(binding.detailAvatar.getContext()).load(pic).into(binding.detailAvatar);
                    } else {
                        binding.detailAvatar.setImageResource(R.drawable.btn_4);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }
}