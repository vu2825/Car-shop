package com.example.carshop.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.TextView;
import android.widget.Toast;

import com.example.carshop.Data.UserDataRepository;
import com.example.carshop.Manager.CartManager;
import com.example.carshop.Domain.CartDomain;
import com.example.carshop.Manager.FavoritesManager;
import com.bumptech.glide.Glide;
import com.example.carshop.Domain.UserProfile;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityProfileBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

public class ProfileActivity extends BaseActivity {
    ActivityProfileBinding binding;
    private FirebaseAuth auth;
    private DatabaseReference userRef;
    private ValueEventListener profileListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        auth = FirebaseAuth.getInstance();

        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            redirectToLogin();
            return;
        }

        userRef = database.getReference("users").child(currentUser.getUid());

        binding.backBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            binding.backBtn.startAnimation(flash);
            finish();
        });
        setupBottomNavigation();
        setupProfileActions();
        loadUserProfile();
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        updateBottomNavigationBadges();
    }
    
    private void setupBottomNavigation() {
        findViewById(R.id.homeBtn).setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            Intent intent = new Intent(ProfileActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
        
        findViewById(R.id.favoritesBtn).setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            Intent intent = new Intent(ProfileActivity.this, FavoritesActivity.class);
            startActivity(intent);
        });
        
        findViewById(R.id.cartBtn).setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            Intent intent = new Intent(ProfileActivity.this, CartActivity.class);
            startActivity(intent);
        });

        findViewById(R.id.historyBtn).setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            Intent intent = new Intent(ProfileActivity.this, HistoryActivity.class);
            startActivity(intent);
        });
        
        findViewById(R.id.profileBtn).setOnClickListener(v -> {
            // Already on profile page
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
        });
        
        updateBottomNavigationBadges();
    }

    private void setupProfileActions() {
        binding.logoutBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            auth.signOut();
            UserDataRepository.stopSync();
            CartManager.getInstance().clear();
            FavoritesManager.getInstance().clear();
            redirectToLogin();
        });

        binding.editProfileSection.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            Intent intent = new Intent(ProfileActivity.this, EditProfileActivity.class);
            intent.putExtra("fullName", binding.userNameTxt.getText().toString());
            intent.putExtra("phoneNumber", binding.userPhoneTxt.getText().toString());
            startActivity(intent);
        });
    }

    private void redirectToLogin() {
        Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void loadUserProfile() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            redirectToLogin();
            return;
        }
        
        // Set initial values - don't set email as name placeholder
        binding.userNameTxt.setText("User");
        
        // Set email from Firebase Auth
        String authEmail = user.getEmail();
        if (authEmail != null) {
            binding.userEmailTxt.setText(authEmail);
            binding.profileDetailEmailTxt.setText(authEmail);
        }
        
        profileListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                UserProfile profile = snapshot.getValue(UserProfile.class);
                if (profile != null) {
                    // Update header profile information - prioritize full name
                    String fullName = profile.getFullName();
                    if (fullName != null && !fullName.isEmpty()) {
                        binding.userNameTxt.setText(fullName);
                        binding.profileDetailNameTxt.setText(fullName);
                    } else {
                        // Only show "New user" if no name is set in profile
                        binding.userNameTxt.setText("New user");
                        binding.profileDetailNameTxt.setText("Not set");
                    }
                    
                    String phone = profile.getPhoneNumber();
                    if (phone != null && !phone.isEmpty()) {
                        binding.userPhoneTxt.setText(phone);
                        binding.profileDetailPhoneTxt.setText(phone);
                    } else {
                        binding.userPhoneTxt.setText("No phone on file");
                        binding.profileDetailPhoneTxt.setText("Not set");
                    }
                    
                    // Update profile details section
                    String email = profile.getEmail();
                    if (email != null && !email.isEmpty()) {
                        binding.profileDetailEmailTxt.setText(email);
                    } else if (authEmail != null) {
                        binding.profileDetailEmailTxt.setText(authEmail);
                    } else {
                        binding.profileDetailEmailTxt.setText("Not set");
                    }
                    
                    String dob = profile.getDob();
                    if (dob != null && !dob.isEmpty()) {
                        binding.profileDetailDobTxt.setText(dob);
                    } else {
                        binding.profileDetailDobTxt.setText("Not set");
                    }
                    
                    String gender = profile.getGender();
                    if (gender != null && !gender.isEmpty() && !gender.equals("Select Gender")) {
                        binding.profileDetailGenderTxt.setText(gender);
                    } else {
                        binding.profileDetailGenderTxt.setText("Not set");
                    }
                    
                    String location = profile.getLocation();
                    if (location != null && !location.isEmpty()) {
                        binding.profileDetailLocationTxt.setText(location);
                    } else {
                        binding.profileDetailLocationTxt.setText("Not set");
                    }
                    
                    // Load profile picture
                    String profilePictureUrl = profile.getProfilePictureUrl();
                    if (profilePictureUrl != null && !profilePictureUrl.isEmpty()) {
                        Glide.with(ProfileActivity.this)
                                .load(profilePictureUrl)
                                .placeholder(R.drawable.profile_icon)
                                .error(R.drawable.profile_icon)
                                .circleCrop()
                                .into(binding.imageView8);
                    } else {
                        binding.imageView8.setImageResource(R.drawable.profile_icon);
                    }
                } else {
                    binding.userNameTxt.setText("New user");
                    binding.userPhoneTxt.setText("No phone on file");
                    binding.profileDetailNameTxt.setText("Not set");
                    binding.profileDetailPhoneTxt.setText("Not set");
                    if (authEmail != null) {
                        binding.profileDetailEmailTxt.setText(authEmail);
                    } else {
                        binding.profileDetailEmailTxt.setText("Not set");
                    }
                    binding.profileDetailDobTxt.setText("Not set");
                    binding.profileDetailGenderTxt.setText("Not set");
                    binding.profileDetailLocationTxt.setText("Not set");
                    binding.imageView8.setImageResource(R.drawable.profile_icon);
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(ProfileActivity.this, "Failed to load profile", Toast.LENGTH_SHORT).show();
            }
        };
        userRef.addValueEventListener(profileListener);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (userRef != null && profileListener != null) {
            userRef.removeEventListener(profileListener);
        }
    }
    
    private void updateBottomNavigationBadges() {
        FavoritesManager favoritesManager = FavoritesManager.getInstance();
        CartManager cartManager = CartManager.getInstance();
        
        TextView favoritesBadge = findViewById(R.id.favoritesBadge);
        TextView cartBadge = findViewById(R.id.cartBadge);
        
        int favoritesCount = favoritesManager.getCount();
        if (favoritesCount > 0) {
            favoritesBadge.setVisibility(View.VISIBLE);
            favoritesBadge.setText(String.valueOf(favoritesCount));
        } else {
            favoritesBadge.setVisibility(View.GONE);
        }
        
        int cartCount = 0;
        for (CartDomain item : cartManager.getCartItems()) {
            cartCount += item.getQuantity();
        }
        if (cartCount > 0) {
            cartBadge.setVisibility(View.VISIBLE);
            cartBadge.setText(String.valueOf(cartCount));
        } else {
            cartBadge.setVisibility(View.GONE);
        }
    }
}