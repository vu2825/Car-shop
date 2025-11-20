package com.example.carshop.Activity;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.example.carshop.Domain.UserProfile;
import com.example.carshop.databinding.ActivityEditProfileBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;

public class EditProfileActivity extends BaseActivity {

    private ActivityEditProfileBinding binding;
    private FirebaseAuth auth;
    private DatabaseReference userRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEditProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        auth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            finish();
            return;
        }

        userRef = database.getReference("users").child(currentUser.getUid());
        binding.emailValue.setText("Email: " + currentUser.getEmail());

        String name = getIntent().getStringExtra("fullName");
        String phone = getIntent().getStringExtra("phoneNumber");
        if (name != null) {
            binding.fullNameInput.setText(name);
        }
        if (phone != null) {
            binding.phoneInput.setText(phone);
        }

        binding.saveProfileBtn.setOnClickListener(v -> saveProfile());
        binding.cancelBtn.setOnClickListener(v -> finish());
    }

    private void saveProfile() {
        String fullName = binding.fullNameInput.getText() != null ? binding.fullNameInput.getText().toString().trim() : "";
        String phone = binding.phoneInput.getText() != null ? binding.phoneInput.getText().toString().trim() : "";

        if (TextUtils.isEmpty(fullName)) {
            binding.nameInputLayout.setError("Name is required");
            return;
        } else {
            binding.nameInputLayout.setError(null);
        }

        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "Session expired. Please log in again.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        UserProfile profile = new UserProfile(fullName, phone);
        userRef.setValue(profile).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(this, "Profile updated", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "Failed to update profile", Toast.LENGTH_SHORT).show();
            }
        });
    }
}


