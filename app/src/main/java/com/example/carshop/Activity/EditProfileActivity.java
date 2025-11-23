package com.example.carshop.Activity;

import android.app.DatePickerDialog;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;

import com.bumptech.glide.Glide;
import com.example.carshop.Domain.UserProfile;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityEditProfileBinding;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Calendar;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EditProfileActivity extends BaseActivity {

    private ActivityEditProfileBinding binding;
    private FirebaseAuth auth;
    private DatabaseReference userRef;
    private StorageReference storageRef;
    private ActivityResultLauncher<String> imagePickerLauncher;
    private Uri selectedImageUri;
    private String currentProfilePictureUrl;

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
        storageRef = FirebaseStorage.getInstance().getReference();

        setupImagePicker();
        setupGenderSpinner();
        setupDobPicker();
        loadUserProfile();
        setupClickListeners();
    }

    private void setupImagePicker() {
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        selectedImageUri = uri;

                        // Load ảnh trực tiếp bằng Glide để tránh lỗi Bitmap
                        Glide.with(this)
                                .load(uri)
                                .placeholder(R.drawable.profile_icon)
                                .error(R.drawable.profile_icon)
                                .circleCrop()
                                .into(binding.profilePictureImageView);
                    }
                }
        );

        binding.profilePictureImageView.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            imagePickerLauncher.launch("image/*");
        });
        binding.editProfilePictureIcon.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            imagePickerLauncher.launch("image/*");
        });
        binding.changePictureText.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            imagePickerLauncher.launch("image/*");
        });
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
        binding.dobInput.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_UP) {
                if (binding.dobInput.getCompoundDrawables()[2] != null &&
                        event.getRawX() >= (binding.dobInput.getRight() - binding.dobInput.getCompoundDrawables()[2].getBounds().width())) {
                    showDatePicker();
                    return true;
                }
            }
            return false;
        });
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        String existingDate = binding.dobInput.getText().toString().trim();
        if (!TextUtils.isEmpty(existingDate)) {
            try {
                String[] parts = existingDate.split("/");
                if (parts.length == 3) {
                    day = Integer.parseInt(parts[0]);
                    month = Integer.parseInt(parts[1]) - 1;
                    year = Integer.parseInt(parts[2]);
                }
            } catch (Exception ignored) {}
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
                    binding.emailInput.setText(profile.getEmail() != null ? profile.getEmail() : "");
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

                    currentProfilePictureUrl = profile.getProfilePictureUrl();
                    if (currentProfilePictureUrl != null && !currentProfilePictureUrl.isEmpty()) {
                        Glide.with(EditProfileActivity.this)
                                .load(currentProfilePictureUrl)
                                .placeholder(R.drawable.profile_icon)
                                .error(R.drawable.profile_icon)
                                .circleCrop()
                                .into(binding.profilePictureImageView);
                    } else {
                        binding.profilePictureImageView.setImageResource(R.drawable.profile_icon);
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(EditProfileActivity.this, "Failed to load profile.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupClickListeners() {
        binding.saveProfileBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            saveProfile();
        });
        binding.cancelBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            finish();
        });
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

        if (selectedImageUri != null) {
            uploadProfilePicture(currentUser.getUid(), fullName, email, phone, dob, gender, location);
        } else {
            UserProfile profile = new UserProfile(fullName, email, phone, dob, gender, location, currentProfilePictureUrl);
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

    private void uploadProfilePicture(String userId, String fullName, String email, String phone, String dob, String gender, String location) {
        if (selectedImageUri == null) {
            Toast.makeText(this, "No image selected", Toast.LENGTH_SHORT).show();
            return;
        }

        StorageReference profilePictureRef = storageRef.child("profile_pictures").child(userId + ".jpg");

        // Check if URI is from internet (http/https)
        String uriString = selectedImageUri.toString();
        if (uriString.startsWith("http://") || uriString.startsWith("https://")) {
            // Download image from internet first, then upload
            downloadAndUploadImage(userId, selectedImageUri, fullName, email, phone, dob, gender, location, profilePictureRef);
        } else {
            // Local file URI, use putFile directly
            uploadLocalImage(profilePictureRef, fullName, email, phone, dob, gender, location);
        }
    }

    private void uploadLocalImage(StorageReference profilePictureRef, String fullName, String email, String phone, String dob, String gender, String location) {
        profilePictureRef.putFile(selectedImageUri)
                .addOnSuccessListener(taskSnapshot ->
                        profilePictureRef.getDownloadUrl().addOnSuccessListener(downloadUri -> {
                            String profilePictureUrl = downloadUri.toString();
                            UserProfile profile = new UserProfile(fullName, email, phone, dob, gender, location, profilePictureUrl);
                            userRef.setValue(profile).addOnCompleteListener(task -> {
                                if (task.isSuccessful()) {
                                    Toast.makeText(EditProfileActivity.this, "Profile updated", Toast.LENGTH_SHORT).show();
                                    finish();
                                } else {
                                    Toast.makeText(EditProfileActivity.this, "Failed to update profile", Toast.LENGTH_SHORT).show();
                                }
                            });
                        }).addOnFailureListener(e -> {
                            e.printStackTrace();
                            Toast.makeText(EditProfileActivity.this, "Failed to get image URL: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        })
                )
                .addOnFailureListener(e -> {
                    e.printStackTrace();
                    Toast.makeText(EditProfileActivity.this, "Failed to upload image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void downloadAndUploadImage(String userId, Uri imageUrl, String fullName, String email, String phone, String dob, String gender, String location, StorageReference profilePictureRef) {
        Toast.makeText(this, "Downloading image...", Toast.LENGTH_SHORT).show();

        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            try {
                URL url = new URL(imageUrl.toString());
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setDoInput(true);
                connection.connect();
                InputStream input = connection.getInputStream();

                // Save to temporary file
                File tempFile = new File(getCacheDir(), "temp_profile_" + userId + ".jpg");
                FileOutputStream output = new FileOutputStream(tempFile);

                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = input.read(buffer)) != -1) {
                    output.write(buffer, 0, bytesRead);
                }
                output.close();
                input.close();
                connection.disconnect();

                // Upload the downloaded file to Firebase Storage
                Uri localUri = Uri.fromFile(tempFile);
                runOnUiThread(() -> {
                    profilePictureRef.putFile(localUri)
                            .addOnSuccessListener(taskSnapshot ->
                                    profilePictureRef.getDownloadUrl().addOnSuccessListener(downloadUri -> {
                                        String profilePictureUrl = downloadUri.toString();
                                        UserProfile profile = new UserProfile(fullName, email, phone, dob, gender, location, profilePictureUrl);
                                        userRef.setValue(profile).addOnCompleteListener(task -> {
                                            // Delete temporary file
                                            if (tempFile.exists()) {
                                                tempFile.delete();
                                            }
                                            if (task.isSuccessful()) {
                                                Toast.makeText(EditProfileActivity.this, "Profile updated", Toast.LENGTH_SHORT).show();
                                                finish();
                                            } else {
                                                Toast.makeText(EditProfileActivity.this, "Failed to update profile", Toast.LENGTH_SHORT).show();
                                            }
                                        });
                                    }).addOnFailureListener(e -> {
                                        if (tempFile.exists()) {
                                            tempFile.delete();
                                        }
                                        e.printStackTrace();
                                        Toast.makeText(EditProfileActivity.this, "Failed to get image URL: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                    })
                            )
                            .addOnFailureListener(e -> {
                                if (tempFile.exists()) {
                                    tempFile.delete();
                                }
                                e.printStackTrace();
                                Toast.makeText(EditProfileActivity.this, "Failed to upload image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            });
                });

            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    Toast.makeText(EditProfileActivity.this, "Failed to download image: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        });
    }
}
