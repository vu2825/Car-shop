package com.example.carshop.Activity;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.content.res.ColorStateList;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.bumptech.glide.Glide;
import com.example.carshop.Adapter.CarsAdapter;
import com.example.carshop.Adapter.CategoryAdapter;
import com.example.carshop.Domain.CarDomain;
import com.example.carshop.Domain.CartDomain;
import com.example.carshop.Domain.CategoryDomain;
import com.example.carshop.Domain.OrderDomain;
import com.example.carshop.Domain.UserProfile;
import com.example.carshop.Manager.CartManager;
import com.example.carshop.Manager.FavoritesManager;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityMainBinding;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import org.jspecify.annotations.NonNull;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends BaseActivity implements CartManager.OnCartChangedListener, FavoritesManager.OnFavoritesChangedListener {
    ActivityMainBinding binding;
    private FirebaseAuth auth;
    private DatabaseReference profileRef;
    private ValueEventListener profileListener;
    private UserProfile userProfile;
    private final ArrayList<CarDomain> allCars = new ArrayList<>();
    private final ArrayList<CarDomain> filteredCars = new ArrayList<>();
    private CarsAdapter carsAdapter;
    private String currentSearchQuery = "";
    private Double minPriceFilter, maxPriceFilter, minSpeedFilter, minEngineOutputFilter, minSeatFilter;
    private String selectedBrandFilter = "";
    private boolean isPopularListExpanded = false;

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
        profileRef.child("lastLoginAt").setValue(System.currentTimeMillis());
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
        BottomNavigationView bottomNavigationView = findViewById(R.id.bottomNavigationView);
        if (bottomNavigationView != null) {
            ViewGroup.MarginLayoutParams params =
                    (ViewGroup.MarginLayoutParams) bottomNavigationView.getLayoutParams();

            ViewCompat.setOnApplyWindowInsetsListener(bottomNavigationView, (v, insets) -> {
                int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;

                params.bottomMargin = bottomInset;
                bottomNavigationView.setLayoutParams(params);

                return insets;
            });
        }

        binding.homeBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            binding.homeBtn.startAnimation(flash);
        });

        binding.favoritesBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            binding.favoritesBtn.startAnimation(flash);
            flash.setAnimationListener(new Animation.AnimationListener() {
                @Override public void onAnimationStart(Animation animation) {}
                @Override public void onAnimationEnd(Animation animation) {
                    startActivity(new Intent(MainActivity.this, FavoritesActivity.class));
                }
                @Override public void onAnimationRepeat(Animation animation) {}
            });
        });

        binding.cartBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            binding.cartBtn.startAnimation(flash);
            flash.setAnimationListener(new Animation.AnimationListener() {
                @Override public void onAnimationStart(Animation animation) {}
                @Override public void onAnimationEnd(Animation animation) {
                    startActivity(new Intent(MainActivity.this, CartActivity.class));
                }
                @Override public void onAnimationRepeat(Animation animation) {}
            });
        });

        binding.historyBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            binding.historyBtn.startAnimation(flash);
            flash.setAnimationListener(new Animation.AnimationListener() {
                @Override public void onAnimationStart(Animation animation) {}
                @Override public void onAnimationEnd(Animation animation) {
                    startActivity(new Intent(MainActivity.this, HistoryActivity.class));
                }
                @Override public void onAnimationRepeat(Animation animation) {}
            });
        });

        binding.profileBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            binding.profileBtn.startAnimation(flash);
            flash.setAnimationListener(new Animation.AnimationListener() {
                @Override public void onAnimationStart(Animation animation) {}
                @Override public void onAnimationEnd(Animation animation) {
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
                        CarDomain car = parseCar(issue);
                        if (car != null) {
                            allCars.add(car);
                        }
                    }
                    Collections.sort(allCars, (c1, c2) -> Double.compare(c2.getRating(), c1.getRating()));
                }
                binding.progressBarPopular.setVisibility(View.GONE);
                applyFilters();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private CarDomain parseCar(DataSnapshot snap) {
        if (snap == null) return null;
        CarDomain car = new CarDomain();
        car.setId(snap.getKey());
        car.setTitle(getString(snap, "title"));
        car.setDescription(getString(snap, "description"));
        car.setPicUrl(getString(snap, "picUrl"));
        car.setTotalCapacity((int) getDouble(snap, "totalCapacity"));
        car.setEngineOutput((int) getDouble(snap, "engineOutput"));
        car.setHighestSpeed((int) getDouble(snap, "highestSpeed"));
        car.setPrice(getDouble(snap, "price"));
        car.setRating(getDouble(snap, "rating"));
        car.setStockQuantity((int) getDouble(snap, "stockQuantity"));
        car.setTotalSold((int) getDouble(snap, "totalSold"));
        car.setCreatedAt(getLong(snap, "createdAt"));
        car.setYear((int) getDouble(snap, "year"));
        car.setMileage((int) getDouble(snap, "mileage"));
        return car;
    }

    private String getString(DataSnapshot snap, String key) {
        Object v = snap.child(key).getValue();
        return v == null ? null : v.toString();
    }

    private double getDouble(DataSnapshot snap, String key) {
        Object v = snap.child(key).getValue();
        if (v instanceof Number) {
            return ((Number) v).doubleValue();
        }
        if (v instanceof String) {
            String s = ((String) v).trim();
            s = s.replace(",", "");
            s = s.replaceAll("[^0-9.-]", "");
            int firstDot = s.indexOf('.');
            int lastDot = s.lastIndexOf('.');
            if (firstDot != lastDot) {
                s = s.replace(".", "");
            }
            try {
                return Double.parseDouble(s);
            } catch (Exception ignored) {
            }
        }
        return 0;
    }

    private long getLong(DataSnapshot snap, String key) {
        Object v = snap.child(key).getValue();
        if (v instanceof Number) {
            return ((Number) v).longValue();
        }
        if (v instanceof String) {
            try {
                return Long.parseLong(((String) v).trim());
            } catch (Exception ignored) {
            }
        }
        return 0;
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
            public void onCancelled(@NonNull DatabaseError error) {}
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
            showNotificationDialog();
        });

        binding.editTextText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = s.toString().trim();
                applyFilters();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        binding.imageView4.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            showFilterDialog();
        });

        binding.textView6.setOnClickListener(v -> {
            isPopularListExpanded = !isPopularListExpanded;
            if (isPopularListExpanded) {
                binding.textView6.setText("Show less");
            } else {
                binding.textView6.setText("View all");
            }
            applyFilters();
        });
    }

    private void showNotificationDialog() {
        FirebaseUser currentUser = auth.getCurrentUser();

        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_notification, null);
        Chip lastLoginChip = dialogView.findViewById(R.id.lastLoginChip);
        ChipGroup orderStatusGroup = dialogView.findViewById(R.id.orderStatusGroup);

        if (userProfile != null && userProfile.getLastLoginAt() > 0) {
            String lastLoginTime = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date(userProfile.getLastLoginAt()));
            lastLoginChip.setText(lastLoginTime);
        } else {
            lastLoginChip.setText("N/A");
        }

        if (currentUser == null || currentUser.getEmail() == null || currentUser.getEmail().trim().isEmpty()) {
            orderStatusGroup.removeAllViews();
            Chip chip = new Chip(MainActivity.this);
            chip.setText("Please log in to view orders");
            chip.setClickable(false);
            chip.setCheckable(false);
            chip.setMaxLines(1);
            chip.setEllipsize(TextUtils.TruncateAt.END);
            ChipGroup.LayoutParams lp = new ChipGroup.LayoutParams(
                    ChipGroup.LayoutParams.MATCH_PARENT,
                    ChipGroup.LayoutParams.WRAP_CONTENT
            );
            chip.setLayoutParams(lp);
            chip.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#EEEEEE")));
            chip.setTextColor(Color.parseColor("#1B1F2C"));
            orderStatusGroup.addView(chip);

            AlertDialog dialog = new AlertDialog.Builder(MainActivity.this)
                    .setView(dialogView)
                    .setPositiveButton("Close", null)
                    .create();
            dialog.setOnShowListener(d -> {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.RED);
            });
            dialog.show();
            return;
        }

        DatabaseReference ordersRef = database.getReference("orders");
        ordersRef.orderByChild("userEmail").equalTo(currentUser.getEmail()).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                ArrayList<OrderDomain> orders = new ArrayList<>();
                for (DataSnapshot orderSnapshot : snapshot.getChildren()) {
                    OrderDomain order = parseOrder(orderSnapshot);
                    if (order != null) orders.add(order);
                }
                Collections.sort(orders, (a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                orderStatusGroup.removeAllViews();
                int count = 0;
                for (OrderDomain order : orders) {
                    if (order.getItems() == null || order.getItems().isEmpty()) continue;
                    List<String> productTitles = new ArrayList<>();
                    for (CartDomain item : order.getItems()) {
                        if (item.getCar() != null && item.getCar().getTitle() != null) {
                            productTitles.add(item.getCar().getTitle());
                        }
                    }
                    if (productTitles.isEmpty()) continue;
                    String products = TextUtils.join(", ", productTitles);
                    String time = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date(order.getCreatedAt()));
                    Chip chip = new Chip(MainActivity.this);
                    chip.setText(time + "  •  " + products + "  •  Status: " + (order.getStatus() != null ? order.getStatus() : ""));
                    chip.setClickable(false);
                    chip.setCheckable(false);
                    chip.setMaxLines(1);
                    chip.setEllipsize(TextUtils.TruncateAt.END);
                    ChipGroup.LayoutParams lp = new ChipGroup.LayoutParams(
                            ChipGroup.LayoutParams.MATCH_PARENT,
                            ChipGroup.LayoutParams.WRAP_CONTENT
                    );
                    chip.setLayoutParams(lp);
                    styleStatusChip(chip, order.getStatus());
                    chip.setClickable(true);
                    chip.setOnClickListener(v -> {
                        View detailView = LayoutInflater.from(MainActivity.this).inflate(R.layout.dialog_notification_detail, null);
                        TextView fullText = detailView.findViewById(R.id.notificationFullText);
                        StringBuilder sb = new StringBuilder();
                        sb.append(time).append("\n");
                        sb.append("Status: ").append(order.getStatus() != null ? order.getStatus() : "").append("\n\n");
                        sb.append("Products:\n");
                        for (String t : productTitles) {
                            sb.append("• ").append(t).append("\n");
                        }
                        fullText.setText(sb.toString());

                        AlertDialog detailDialog = new AlertDialog.Builder(MainActivity.this)
                                .setView(detailView)
                                .setNegativeButton("Close", null)
                                .create();
                        detailDialog.setOnShowListener(dd -> {
                            android.widget.Button negative = detailDialog.getButton(AlertDialog.BUTTON_NEGATIVE);
                            if (negative != null) negative.setTextColor(Color.parseColor("#E53935"));
                        });
                        if (detailDialog.getWindow() != null) {
                            detailDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
                        }
                        detailDialog.show();
                    });
                    orderStatusGroup.addView(chip);
                    count++;
                    if (count >= 5) break;
                }
                if (orderStatusGroup.getChildCount() == 0) {
                    Chip chip = new Chip(MainActivity.this);
                    chip.setText("No recent orders");
                    chip.setClickable(false);
                    chip.setCheckable(false);
                    chip.setMaxLines(1);
                    chip.setEllipsize(TextUtils.TruncateAt.END);
                    ChipGroup.LayoutParams lp = new ChipGroup.LayoutParams(
                            ChipGroup.LayoutParams.MATCH_PARENT,
                            ChipGroup.LayoutParams.WRAP_CONTENT
                    );
                    chip.setLayoutParams(lp);
                    chip.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#EEEEEE")));
                    chip.setTextColor(Color.parseColor("#1B1F2C"));
                    orderStatusGroup.addView(chip);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                orderStatusGroup.removeAllViews();
                Chip chip = new Chip(MainActivity.this);
                chip.setText("Failed to load order status");
                chip.setClickable(false);
                chip.setCheckable(false);
                chip.setMaxLines(1);
                chip.setEllipsize(TextUtils.TruncateAt.END);
                ChipGroup.LayoutParams lp = new ChipGroup.LayoutParams(
                        ChipGroup.LayoutParams.MATCH_PARENT,
                        ChipGroup.LayoutParams.WRAP_CONTENT
                );
                chip.setLayoutParams(lp);
                chip.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#FFEBEE")));
                chip.setTextColor(Color.parseColor("#1B1F2C"));
                orderStatusGroup.addView(chip);
            }
        });

        AlertDialog dialog = new AlertDialog.Builder(MainActivity.this)
                .setView(dialogView)
                .setPositiveButton("Close", null)
                .create();
        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.RED);
        });
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.show();

    }

    private CartDomain parseCart(DataSnapshot snap) {
        if (snap == null) return null;
        CartDomain cart = new CartDomain();
        Object q = snap.child("quantity").getValue();
        int quantity = 0;
        if (q instanceof Number) quantity = ((Number) q).intValue();
        else if (q instanceof String) {
            try { quantity = Integer.parseInt(((String) q).trim().replaceAll("[^0-9]", "")); } catch (Exception ignored) {}
        }
        cart.setQuantity(quantity);
        CarDomain car = parseCar(snap.child("car"));
        cart.setCar(car);
        return cart;
    }

    private OrderDomain parseOrder(DataSnapshot snap) {
        if (snap == null) return null;
        OrderDomain order = new OrderDomain();
        order.setId(snap.getKey());
        order.setStatus(getString(snap, "status"));
        order.setCreatedAt(getLong(snap, "createdAt"));
        ArrayList<CartDomain> items = new ArrayList<>();
        DataSnapshot itemsSnap = snap.child("items");
        for (DataSnapshot child : itemsSnap.getChildren()) {
            CartDomain c = parseCart(child);
            if (c != null) items.add(c);
        }
        order.setItems(items);
        return order;
    }

    private void styleStatusChip(Chip chip, String status) {
        String s = status == null ? "" : status.toUpperCase(java.util.Locale.US);
        int bg;
        switch (s) {
            case com.example.carshop.Domain.OrderStatus.PLACED:
                bg = Color.parseColor("#E3F2FD");
                break;
            case com.example.carshop.Domain.OrderStatus.PROCESSING:
                bg = Color.parseColor("#FFF3E0");
                break;
            case com.example.carshop.Domain.OrderStatus.SHIPPING:
                bg = Color.parseColor("#E0F2F1");
                break;
            case com.example.carshop.Domain.OrderStatus.DELIVERED:
                bg = Color.parseColor("#E8F5E9");
                break;
            case com.example.carshop.Domain.OrderStatus.CANCELLED:
                bg = Color.parseColor("#FFEBEE");
                break;
            default:
                bg = Color.parseColor("#EEEEEE");
        }
        chip.setChipBackgroundColor(ColorStateList.valueOf(bg));
        chip.setTextColor(Color.parseColor("#1B1F2C"));
    }

    private void onCategorySelected(String categoryName) {
        if (categoryName == null) {
            selectedBrandFilter = "";
        } else if (categoryName.equalsIgnoreCase(selectedBrandFilter)) {
            selectedBrandFilter = "";
        } else {
            selectedBrandFilter = categoryName;
        }
        applyFilters();
    }

    private void showFilterDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_filter, null);

        EditText minPriceInput = dialogView.findViewById(R.id.minPriceInput);
        EditText maxPriceInput = dialogView.findViewById(R.id.maxPriceInput);
        EditText minSpeedInput = dialogView.findViewById(R.id.minSpeedInput);
        EditText minEngineInput = dialogView.findViewById(R.id.minEngineInput);
        EditText minSeatInput = dialogView.findViewById(R.id.minSeatInput);

        if (minPriceFilter != null) minPriceInput.setText(java.text.NumberFormat.getNumberInstance(new java.util.Locale("vi","VN")).format(minPriceFilter.longValue()));
        if (maxPriceFilter != null) maxPriceInput.setText(java.text.NumberFormat.getNumberInstance(new java.util.Locale("vi","VN")).format(maxPriceFilter.longValue()));
        if (minSpeedFilter != null) minSpeedInput.setText(String.valueOf(minSpeedFilter));
        if (minEngineOutputFilter != null) minEngineInput.setText(String.valueOf(minEngineOutputFilter));
        if (minSeatFilter != null) minSeatInput.setText(String.valueOf(minSeatFilter));

        attachCurrencyFormatter(minPriceInput);
        attachCurrencyFormatter(maxPriceInput);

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
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setBackgroundColor(Color.parseColor("#000000"));
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.WHITE);
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.parseColor("#666666"));
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(Color.parseColor("#E53935"));
        });

        dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        dialog.show();
    }

    private void applyFilters() {
        if (carsAdapter == null) return;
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

        Collections.sort(filteredCars, (a, b) -> {
            int bySold = Integer.compare(b.getTotalSold(), a.getTotalSold());
            if (bySold != 0) return bySold;
            return Double.compare(b.getRating(), a.getRating());
        });

        ArrayList<CarDomain> listToShow = new ArrayList<>();
        if (isPopularListExpanded) {
            listToShow.addAll(filteredCars);
        } else {
            for (int i = 0; i < filteredCars.size() && i < 6; i++) {
                listToShow.add(filteredCars.get(i));
            }
        }
        carsAdapter.setItems(listToShow);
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
        double speed = car.getHighestSpeed(); // Corrected: Direct use of int value
        return speed >= minSpeedFilter;
    }

    private boolean matchesEngineOutput(CarDomain car) {
        if (minEngineOutputFilter == null) return true;
        double power = car.getEngineOutput(); // Corrected: Direct use of int value
        return power >= minEngineOutputFilter;
    }

    private boolean matchesSeats(CarDomain car) {
        if (minSeatFilter == null) return true;
        double seats = car.getTotalCapacity(); // Corrected: Direct use of int value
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
        String digits = text.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return null;
        try {
            return Double.parseDouble(digits);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid number: " + text, Toast.LENGTH_SHORT).show();
            return null;
        }
    }

    private double parseNumericValue(String raw) {
        if (raw == null) return 0;
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return 0;
        try {
            return Double.parseDouble(digits);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void attachCurrencyFormatter(android.widget.EditText input) {
        java.util.Locale locale = new java.util.Locale("vi","VN");
        java.text.NumberFormat nf = java.text.NumberFormat.getNumberInstance(locale);
        input.addTextChangedListener(new android.text.TextWatcher() {
            boolean selfChange = false;
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(android.text.Editable s) {
                if (selfChange) return;
                String raw = s.toString();
                String digits = raw.replaceAll("[^0-9]", "");
                if (digits.isEmpty()) return;
                try {
                    long value = Long.parseLong(digits);
                    String formatted = nf.format(value);
                    if (!formatted.equals(raw)) {
                        selfChange = true;
                        input.setText(formatted);
                        input.setSelection(formatted.length());
                        selfChange = false;
                    }
                } catch (Exception ignored) {}
            }
        });
    }

    private void loadUserHeader(FirebaseUser currentUser) {
        binding.userNameHeader.setText("User");
        profileListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                userProfile = snapshot.getValue(UserProfile.class);
                if (userProfile != null && userProfile.getFullName() != null && !userProfile.getFullName().isEmpty()) {
                    binding.userNameHeader.setText(userProfile.getFullName());
                } else if (currentUser.getDisplayName() != null && !currentUser.getDisplayName().isEmpty()) {
                    binding.userNameHeader.setText(currentUser.getDisplayName());
                }
                else {
                    binding.userNameHeader.setText("User");
                }
                if (userProfile != null && userProfile.getProfilePictureUrl() != null && !userProfile.getProfilePictureUrl().isEmpty()) {
                    Glide.with(MainActivity.this).load(userProfile.getProfilePictureUrl()).placeholder(R.drawable.profile_icon).error(R.drawable.profile_icon).circleCrop().into(binding.imageView2);
                } else {
                    binding.imageView2.setImageResource(R.drawable.profile_icon);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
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
