package com.example.carshop.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.example.carshop.Manager.CartManager;
import com.example.carshop.Domain.CartDomain;
import com.example.carshop.Manager.FavoritesManager;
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

        binding.backBtn.setOnClickListener(v -> finish());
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
            Intent intent = new Intent(ProfileActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
        
        findViewById(R.id.favoritesBtn).setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, FavoritesActivity.class);
            startActivity(intent);
        });
        
        findViewById(R.id.cartBtn).setOnClickListener(v -> {
            Intent intent = new Intent(ProfileActivity.this, CartActivity.class);
            startActivity(intent);
        });
        
        findViewById(R.id.profileBtn).setOnClickListener(v -> {
            // Already on profile page
        });
        
        updateBottomNavigationBadges();
    }

    private void setupProfileActions() {
        binding.logoutBtn.setOnClickListener(v -> {
            auth.signOut();
            CartManager.getInstance().clear();
            FavoritesManager.getInstance().clear();
            redirectToLogin();
        });

        binding.editProfileSection.setOnClickListener(v -> {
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
        binding.userEmailTxt.setText(user.getEmail());
        profileListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                UserProfile profile = snapshot.getValue(UserProfile.class);
                if (profile != null) {
                    binding.userNameTxt.setText(profile.getFullName());
                    String phone = profile.getPhoneNumber();
                    if (phone == null || phone.isEmpty()) {
                        binding.userPhoneTxt.setText("No phone on file");
                    } else {
                        binding.userPhoneTxt.setText(phone);
                    }
                } else {
                    binding.userNameTxt.setText("New user");
                    binding.userPhoneTxt.setText("No phone on file");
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