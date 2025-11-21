package com.example.carshop.Activity;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.example.carshop.Domain.UserProfile;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityEditProfileBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.util.Calendar;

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

        setupGenderSpinner();
        setupDobPicker();
        loadUserProfile();
        setupClickListeners();
    }

    private void setupGenderSpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.gender_options,
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.genderSpinner.setAdapter(adapter);
    }

    private void setupDobPicker() {
        binding.dobInput.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_UP) {
                    // Check if the click was on the calendar icon (drawableEnd)
                    if (binding.dobInput.getCompoundDrawables()[2] != null) {
                        if (event.getRawX() >= (binding.dobInput.getRight() - binding.dobInput.getCompoundDrawables()[2].getBounds().width())) {
                            showDatePicker();
                            return true;
                        }
                    }
                }
                return false;
            }
        });
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        // If there's an existing date, parse it to set initial values
        String existingDate = binding.dobInput.getText().toString().trim();
        if (!TextUtils.isEmpty(existingDate)) {
            try {
                // Parse format: DD/MM/YYYY
                String[] parts = existingDate.split("/");
                if (parts.length == 3) {
                    day = Integer.parseInt(parts[0]);
                    month = Integer.parseInt(parts[1]) - 1; // Calendar months are 0-based
                    year = Integer.parseInt(parts[2]);
                }
            } catch (Exception e) {
                // If parsing fails, use current date
            }
        }

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    String date = String.format("%02d/%02d/%04d", selectedDay, selectedMonth + 1, selectedYear);
                    binding.dobInput.setText(date);
                },
                year, month, day
        );
        datePickerDialog.show();
    }

    private void loadUserProfile() {
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser != null && currentUser.getEmail() != null) {
            binding.emailInput.setText(currentUser.getEmail());
        }
        
        userRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                UserProfile profile = snapshot.getValue(UserProfile.class);
                if (profile != null) {
                    binding.fullNameInput.setText(profile.getFullName() != null ? profile.getFullName() : "");
                    if (profile.getEmail() != null && !profile.getEmail().isEmpty()) {
                        binding.emailInput.setText(profile.getEmail());
                    }
                    binding.phoneInput.setText(profile.getPhoneNumber() != null ? profile.getPhoneNumber() : "");
                    binding.dobInput.setText(profile.getDob() != null ? profile.getDob() : "");
                    if (profile.getGender() != null && !profile.getGender().isEmpty()) {
                        String[] genders = getResources().getStringArray(R.array.gender_options);
                        for (int i = 0; i < genders.length; i++) {
                            if (genders[i].equals(profile.getGender())) {
                                binding.genderSpinner.setSelection(i);
                                break;
                            }
                        }
                    }
                    binding.locationInput.setText(profile.getLocation() != null ? profile.getLocation() : "");
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(EditProfileActivity.this, "Failed to load profile.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupClickListeners() {
        binding.saveProfileBtn.setOnClickListener(v -> saveProfile());
        binding.cancelBtn.setOnClickListener(v -> finish());
    }

    private void saveProfile() {
        String fullName = binding.fullNameInput.getText() != null ? binding.fullNameInput.getText().toString().trim() : "";
        String email = binding.emailInput.getText() != null ? binding.emailInput.getText().toString().trim() : "";
        String phone = binding.phoneInput.getText() != null ? binding.phoneInput.getText().toString().trim() : "";
        String dob = binding.dobInput.getText() != null ? binding.dobInput.getText().toString().trim() : "";
        String gender = binding.genderSpinner.getSelectedItem() != null ? binding.genderSpinner.getSelectedItem().toString() : "";
        String location = binding.locationInput.getText() != null ? binding.locationInput.getText().toString().trim() : "";

        if (TextUtils.isEmpty(fullName)) {
            Toast.makeText(this, "Name is required", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "Session expired. Please log in again.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        UserProfile profile = new UserProfile(fullName, email, phone, dob, gender, location);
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
