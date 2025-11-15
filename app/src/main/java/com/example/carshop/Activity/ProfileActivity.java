package com.example.carshop.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.carshop.Domain.CartManager;
import com.example.carshop.Domain.CartItem;
import com.example.carshop.Domain.FavoritesManager;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityProfileBinding;

public class ProfileActivity extends BaseActivity {
    ActivityProfileBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.backBtn.setOnClickListener(v -> finish());
        setupBottomNavigation();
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
        for (CartItem item : cartManager.getCartItems()) {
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