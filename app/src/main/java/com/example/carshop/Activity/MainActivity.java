package com.example.carshop.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.carshop.Adapter.CarsAdapter;
import com.example.carshop.Adapter.CategoryAdapter;
import com.example.carshop.Domain.CarDomain;
import com.example.carshop.Domain.CartDomain;
import com.example.carshop.Domain.UserProfile;
import com.example.carshop.Manager.CartManager;
import com.example.carshop.Domain.CategoryDomain;
import com.example.carshop.Manager.FavoritesManager;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityMainBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import org.jspecify.annotations.NonNull;

import java.util.ArrayList;

public class MainActivity extends BaseActivity {
    ActivityMainBinding binding;
    private FirebaseAuth auth;
    private DatabaseReference profileRef;
    private ValueEventListener profileListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        auth = FirebaseAuth.getInstance();

        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            redirectToLogin();
            return;
        }

        profileRef = database.getReference("users").child(currentUser.getUid());
        loadUserHeader(currentUser);

        initCategoryList();
        initPopularList();
        bottomNavigation();
        updateCartIcon();
        updateFavoritesIcon();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateCartIcon();
        updateFavoritesIcon();
    }

    private void bottomNavigation() {
        // Home button (btn_1) - already on main page, do nothing
        binding.homeBtn.setOnClickListener(v -> {
            // Already on main page
        });
        
        // Favorites button (btn_2)
        binding.favoritesBtn.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, FavoritesActivity.class)));
        
        binding.profileBtn.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, ProfileActivity.class)));
        binding.cartBtn.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, CartActivity.class)));
    }
    
    private void updateFavoritesIcon() {
        FavoritesManager favoritesManager = FavoritesManager.getInstance();
        int count = favoritesManager.getCount();
        if (count > 0) {
            binding.favoritesBadge.setVisibility(View.VISIBLE);
            binding.favoritesBadge.setText(String.valueOf(count));
        } else {
            binding.favoritesBadge.setVisibility(View.GONE);
        }
    }

    private void updateCartIcon() {
        binding.cartIcon.setImageResource(R.drawable.btn_3);
        CartManager cartManager = CartManager.getInstance();
        ArrayList<CartDomain> items = cartManager.getCartItems();
        int totalCount = 0;
        for (CartDomain item : items) {
            totalCount += item.getQuantity();
        }
        if (totalCount > 0) {
            binding.cartBadge.setVisibility(View.VISIBLE);
            binding.cartBadge.setText(String.valueOf(totalCount));
        } else {
            binding.cartBadge.setVisibility(View.GONE);
        }
    }

    private void initPopularList() {
        DatabaseReference myref = database.getReference("Cars");
        binding.progressBarPopular.setVisibility(View.VISIBLE);
        ArrayList<CarDomain> items = new ArrayList<>();

        myref.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    for (DataSnapshot issue : snapshot.getChildren()) {
                        items.add(issue.getValue(CarDomain.class));
                    }
                    if (!items.isEmpty()) {
                        binding.recyclerViewPopular.setLayoutManager(new GridLayoutManager(MainActivity.this, 2));
                        binding.recyclerViewPopular.setAdapter(new CarsAdapter(items));
                        binding.recyclerViewPopular.setNestedScrollingEnabled(true);
                    }
                    binding.progressBarPopular.setVisibility(View.GONE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }

    private void initCategoryList() {
        DatabaseReference myref = database.getReference("Category");
        binding.progressBarCategory.setVisibility(View.VISIBLE);

        ArrayList<CategoryDomain> categoryModels = new ArrayList<>();
        myref.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    for (DataSnapshot issue : snapshot.getChildren()) {
                        categoryModels.add(issue.getValue(CategoryDomain.class));
                    }
                    if (!categoryModels.isEmpty()) {
                        binding.recyclerViewCategory.setLayoutManager(new LinearLayoutManager(MainActivity.this, LinearLayoutManager.HORIZONTAL, false));
                        binding.recyclerViewCategory.setAdapter(new CategoryAdapter(categoryModels));
                        binding.recyclerViewCategory.setNestedScrollingEnabled(false);
                    }
                    binding.progressBarCategory.setVisibility(View.GONE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }

    private void loadUserHeader(FirebaseUser currentUser) {
        binding.userNameHeader.setText(currentUser.getEmail() != null ? currentUser.getEmail() : "User");
        profileListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                UserProfile profile = snapshot.getValue(UserProfile.class);
                if (profile != null && profile.getFullName() != null && !profile.getFullName().isEmpty()) {
                    binding.userNameHeader.setText(profile.getFullName());
                } else if (currentUser.getDisplayName() != null && !currentUser.getDisplayName().isEmpty()) {
                    binding.userNameHeader.setText(currentUser.getDisplayName());
                } else if (currentUser.getEmail() != null) {
                    binding.userNameHeader.setText(currentUser.getEmail());
                } else {
                    binding.userNameHeader.setText("User");
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // ignore
            }
        };
        profileRef.addValueEventListener(profileListener);
    }

    private void redirectToLogin() {
        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (profileRef != null && profileListener != null) {
            profileRef.removeEventListener(profileListener);
        }
    }
}