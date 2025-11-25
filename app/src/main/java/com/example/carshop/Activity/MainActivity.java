package com.example.carshop.Activity;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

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
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import org.jspecify.annotations.NonNull;

import java.util.ArrayList;

public class MainActivity extends BaseActivity implements CartManager.OnCartChangedListener, FavoritesManager.OnFavoritesChangedListener {
    ActivityMainBinding binding;
    private FirebaseAuth auth;
    private DatabaseReference profileRef;
    private ValueEventListener profileListener;
    private final ArrayList<CarDomain> allCars = new ArrayList<>();
    private final ArrayList<CarDomain> filteredCars = new ArrayList<>();
    private CarsAdapter carsAdapter;
    private String currentSearchQuery = "";
    private Double minPriceFilter, maxPriceFilter, minSpeedFilter, minEngineOutputFilter, minSeatFilter;
    private String selectedBrandFilter = "";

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
        setupBottomNavigation();
        setupSearchAndFilters();

        CartManager.getInstance().addListener(this);
        FavoritesManager.getInstance().addListener(this);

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
        // Home button (btn_1) - already on main page, do nothing
        binding.homeBtn.setOnClickListener(v -> {
            // Already on main page
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            binding.homeBtn.startAnimation(flash);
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

        // History button
        binding.historyBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            binding.historyBtn.startAnimation(flash);

            flash.setAnimationListener(new Animation.AnimationListener() {
                @Override public void onAnimationStart(Animation animation) {}

                @Override
                public void onAnimationEnd(Animation animation) {
                    startActivity(new Intent(MainActivity.this, HistoryActivity.class));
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
        if (carsAdapter == null) {
            carsAdapter = new CarsAdapter(new ArrayList<>());
            binding.recyclerViewPopular.setLayoutManager(new GridLayoutManager(MainActivity.this, 2));
            binding.recyclerViewPopular.setAdapter(carsAdapter);
            binding.recyclerViewPopular.setNestedScrollingEnabled(true);
        }

        myref.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                allCars.clear();
                if (snapshot.exists()) {
                    for (DataSnapshot issue : snapshot.getChildren()) {
                        CarDomain car = issue.getValue(CarDomain.class);
                        if (car != null) {
                            allCars.add(car);
                        }
                    }
                }
                binding.progressBarPopular.setVisibility(View.GONE);
                applyFilters();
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
                        binding.recyclerViewCategory.setAdapter(new CategoryAdapter(categoryModels, MainActivity.this::onCategorySelected));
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

    private void setupSearchAndFilters() {
        binding.imageView2.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            startActivity(new Intent(MainActivity.this, ProfileActivity.class));
        });

        binding.imageView3.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            // TODO: Add notification activity
        });

        binding.editTextText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = s.toString().trim();
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.imageView4.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            showFilterDialog();
        });
    }

    private void onCategorySelected(String categoryName) {
        if (categoryName == null) {
            selectedBrandFilter = "";
        } else if (categoryName.equalsIgnoreCase(selectedBrandFilter)) {
            // tapping again clears the filter
            selectedBrandFilter = "";
        } else {
            selectedBrandFilter = categoryName;
        }
        applyFilters();
    }

    private void showFilterDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_filter, null);

        // Lấy các ô input
        EditText minPriceInput = dialogView.findViewById(R.id.minPriceInput);
        EditText maxPriceInput = dialogView.findViewById(R.id.maxPriceInput);
        EditText minSpeedInput = dialogView.findViewById(R.id.minSpeedInput);
        EditText minEngineInput = dialogView.findViewById(R.id.minEngineInput);
        EditText minSeatInput = dialogView.findViewById(R.id.minSeatInput);

        // Set giá trị nếu có
        if (minPriceFilter != null) minPriceInput.setText(String.valueOf(minPriceFilter));
        if (maxPriceFilter != null) maxPriceInput.setText(String.valueOf(maxPriceFilter));
        if (minSpeedFilter != null) minSpeedInput.setText(String.valueOf(minSpeedFilter));
        if (minEngineOutputFilter != null) minEngineInput.setText(String.valueOf(minEngineOutputFilter));
        if (minSeatFilter != null) minSeatInput.setText(String.valueOf(minSeatFilter));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setPositiveButton("Apply", (d, w) -> {
                    minPriceFilter = parseDoubleOrNull(minPriceInput.getText().toString());
                    maxPriceFilter = parseDoubleOrNull(maxPriceInput.getText().toString());
                    minSpeedFilter = parseDoubleOrNull(minSpeedInput.getText().toString());
                    minEngineOutputFilter = parseDoubleOrNull(minEngineInput.getText().toString());
                    minSeatFilter = parseDoubleOrNull(minSeatInput.getText().toString());
                    applyFilters();
                })
                .setNegativeButton("Cancel", null)
                .setNeutralButton("Clear", (d, w) -> {
                    minPriceFilter = null;
                    maxPriceFilter = null;
                    minSpeedFilter = null;
                    minEngineOutputFilter = null;
                    minSeatFilter = null;
                    applyFilters();
                })
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setBackgroundColor(Color.parseColor("#000000"));
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setTextColor(Color.WHITE);

            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                    .setTextColor(Color.parseColor("#666666"));

            dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                    .setTextColor(Color.parseColor("#E53935"));
        });

        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        dialog.show();

    }

    private void applyFilters() {
        if (carsAdapter == null) {
            return;
        }
        filteredCars.clear();
        for (CarDomain car : allCars) {
            if (!matchesSearch(car)) continue;
            if (!matchesPrice(car)) continue;
            if (!matchesSpeed(car)) continue;
            if (!matchesEngineOutput(car)) continue;
            if (!matchesSeats(car)) continue;
            if (!matchesBrand(car)) continue;
            filteredCars.add(car);
        }
        carsAdapter.setItems(new ArrayList<>(filteredCars));
    }

    private boolean matchesSearch(CarDomain car) {
        if (currentSearchQuery.isEmpty()) return true;
        return car.getTitle() != null && car.getTitle().toLowerCase().contains(currentSearchQuery.toLowerCase());
    }

    private boolean matchesPrice(CarDomain car) {
        if (minPriceFilter != null && car.getPrice() < minPriceFilter) return false;
        if (maxPriceFilter != null && car.getPrice() > maxPriceFilter) return false;
        return true;
    }

    private boolean matchesSpeed(CarDomain car) {
        if (minSpeedFilter == null) return true;
        double speed = parseNumericValue(car.getHighestSpeed());
        return speed >= minSpeedFilter;
    }

    private boolean matchesEngineOutput(CarDomain car) {
        if (minEngineOutputFilter == null) return true;
        double power = parseNumericValue(car.getEngineOutput());
        return power >= minEngineOutputFilter;
    }

    private boolean matchesSeats(CarDomain car) {
        if (minSeatFilter == null) return true;
        double seats = parseNumericValue(car.getTotalCapacity());
        return seats >= minSeatFilter;
    }

    private boolean matchesBrand(CarDomain car) {
        if (selectedBrandFilter == null || selectedBrandFilter.isEmpty()) return true;
        String title = car.getTitle();
        if (title == null) return false;
        return title.toLowerCase().contains(selectedBrandFilter.toLowerCase());
    }

    private Double parseDoubleOrNull(String text) {
        if (text == null || text.trim().isEmpty()) return null;
        try {
            return Double.parseDouble(text.trim());
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid number: " + text, Toast.LENGTH_SHORT).show();
            return null;
        }
    }

    private double parseNumericValue(String raw) {
        if (raw == null) return 0;
        String digits = raw.replaceAll("[^0-9.]", "");
        if (digits.isEmpty()) return 0;
        try {
            return Double.parseDouble(digits);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void loadUserHeader(FirebaseUser currentUser) {
        // Set initial value to "User" instead of email
        binding.userNameHeader.setText("User");

        profileListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                UserProfile profile = snapshot.getValue(UserProfile.class);
                if (profile != null && profile.getFullName() != null && !profile.getFullName().isEmpty()) {
                    // Priority 1: Show full name from profile
                    binding.userNameHeader.setText(profile.getFullName());
                } else if (currentUser.getDisplayName() != null && !currentUser.getDisplayName().isEmpty()) {
                    // Priority 2: Show display name from Firebase Auth
                    binding.userNameHeader.setText(currentUser.getDisplayName());
                } else {
                    // Priority 3: Show generic "User" if no name available
                    binding.userNameHeader.setText("User");
                }
                
                // Load profile picture
                if (profile != null && profile.getProfilePictureUrl() != null && !profile.getProfilePictureUrl().isEmpty()) {
                    Glide.with(MainActivity.this)
                            .load(profile.getProfilePictureUrl())
                            .placeholder(R.drawable.profile_icon)
                            .error(R.drawable.profile_icon)
                            .circleCrop()
                            .into(binding.imageView2);
                } else {
                    binding.imageView2.setImageResource(R.drawable.profile_icon);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                // If error loading, show generic "User"
                binding.userNameHeader.setText("User");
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
        CartManager.getInstance().removeListener(this);
        FavoritesManager.getInstance().removeListener(this);
    }

    @Override
    public void onFavoritesChanged() {
        runOnUiThread(this::updateFavoritesIcon);
    }

    @Override
    public void onCartChanged() {
        runOnUiThread(this::updateCartIcon);
    }
}