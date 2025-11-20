package com.example.carshop.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.carshop.Adapter.CarsAdapter;
import com.example.carshop.Adapter.CategoryAdapter;
import com.example.carshop.Domain.CarDomain;
import com.example.carshop.Domain.CartDomain;
import com.example.carshop.Manager.CartManager;
import com.example.carshop.Domain.CategoryDomain;
import com.example.carshop.Manager.FavoritesManager;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityMainBinding;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import org.jspecify.annotations.NonNull;

import java.util.ArrayList;

public class MainActivity extends BaseActivity {
    ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        initCategoryList();
        initPopularList();
        setupBottomNavigation();
        updateCartIcon();
        updateFavoritesIcon();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateCartIcon();
        updateFavoritesIcon();
    }

    private void setupBottomNavigation() {

        // Home button (btn_1)
        binding.homeBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            binding.homeBtn.startAnimation(flash);
            // Không chuyển activity vì đang ở màn này
        });

        // Favorites button (btn_2)
        binding.favoritesBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            binding.favoritesBtn.startAnimation(flash);

            flash.setAnimationListener(new Animation.AnimationListener() {
                @Override public void onAnimationStart(Animation animation) {}

                @Override
                public void onAnimationEnd(Animation animation) {
                    startActivity(new Intent(MainActivity.this, FavoritesActivity.class));
                }

                @Override public void onAnimationRepeat(Animation animation) {}
            });
        });

        // Cart button
        binding.cartBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            binding.cartBtn.startAnimation(flash);

            flash.setAnimationListener(new Animation.AnimationListener() {
                @Override public void onAnimationStart(Animation animation) {}

                @Override
                public void onAnimationEnd(Animation animation) {
                    startActivity(new Intent(MainActivity.this, CartActivity.class));
                }

                @Override public void onAnimationRepeat(Animation animation) {}
            });
        });

        // Profile button
        binding.profileBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            binding.profileBtn.startAnimation(flash);

            flash.setAnimationListener(new Animation.AnimationListener() {
                @Override public void onAnimationStart(Animation animation) {}

                @Override
                public void onAnimationEnd(Animation animation) {
                    startActivity(new Intent(MainActivity.this, ProfileActivity.class));
                }

                @Override public void onAnimationRepeat(Animation animation) {}
            });
        });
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

    private void updateFavoritesIcon() {
        FavoritesManager favoritesManager = FavoritesManager.getInstance();
        int favoritesCount = favoritesManager.getCount();
        if (favoritesCount > 0) {
            binding.favoritesBadge.setVisibility(View.VISIBLE);
            binding.favoritesBadge.setText(String.valueOf(favoritesCount));
        } else {
            binding.favoritesBadge.setVisibility(View.GONE);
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
}
