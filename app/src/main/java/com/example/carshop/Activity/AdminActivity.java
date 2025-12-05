package com.example.carshop.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.carshop.Adapter.RecentListingsAdapter;
import com.example.carshop.Domain.CarDomain;
import com.example.carshop.Domain.OrderStatus;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityAdminBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class AdminActivity extends BaseActivity {
    private ActivityAdminBinding binding;
    private FirebaseAuth auth;
    private DatabaseReference carsRef, ordersRef, usersRef;
    private RecentListingsAdapter recentListingsAdapter;
    private Query recentListingsQuery;
    private ValueEventListener recentListingsListener;
    private ValueEventListener totalCarsListener, ordersListener;
    private ValueEventListener newListingsListener, userActivityListener;
    private Query newListingsQuery, userActivityQuery;
    private final NumberFormat integerFormatter = NumberFormat.getIntegerInstance(Locale.US);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        auth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            redirectToLogin();
            return;
        }

        FirebaseDatabase database = FirebaseDatabase.getInstance();
        carsRef = database.getReference("Cars");
        ordersRef = database.getReference("orders");
        usersRef = database.getReference("users");

        applyBottomNavigationInsets(binding.adminBottomNav);
        setupBottomNavigation();
        setupRecentListingsSection();
        loadStatistics();
        loadRecentListings();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        removeListener(carsRef, totalCarsListener);
        removeListener(newListingsQuery, newListingsListener);
        removeListener(ordersRef, ordersListener);
        removeListener(userActivityQuery, userActivityListener);
        removeListener(recentListingsQuery, recentListingsListener);
    }

    private void setupBottomNavigation() {
        binding.dashboardBtn.setOnClickListener(v -> {
            // Already on this activity
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
        });

        binding.listingsBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            Intent intent = new Intent(this, ListingsActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        });

        binding.ordersBtn.setOnClickListener(v -> {Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            Intent intent = new Intent(this, AdminOrdersActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        });

        binding.usersBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            Intent intent = new Intent(this, AdminUsersActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        });

        binding.settingsBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            Intent intent = new Intent(this, AdminSettingsActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        });
    }

    private void setupRecentListingsSection() {
        recentListingsAdapter = new RecentListingsAdapter();
        binding.recentListingsRecycler.setLayoutManager(new LinearLayoutManager(this));
        binding.recentListingsRecycler.setAdapter(recentListingsAdapter);
    }

    private void loadStatistics() {
        totalCarsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                updateStat(binding.totalCarsValue, snapshot.getChildrenCount());
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };
        carsRef.addValueEventListener(totalCarsListener);

        long sevenDaysAgo = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000L);
        newListingsQuery = carsRef.orderByChild("createdAt").startAt(sevenDaysAgo);
        newListingsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                updateStat(binding.newListingsValue, snapshot.getChildrenCount());
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };
        newListingsQuery.addValueEventListener(newListingsListener);

        ordersListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                long undelivered = 0;
                for (DataSnapshot child : snapshot.getChildren()) {
                    Object raw = child.child("status").getValue();
                    String status = raw == null ? "" : raw.toString();
                    if (!OrderStatus.isDelivered(status) && !OrderStatus.CANCELLED.equalsIgnoreCase(status)) {
                        undelivered++;
                    }
                }
                updateStat(binding.pendingOrdersValue, undelivered);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };
        ordersRef.addValueEventListener(ordersListener);

        userActivityQuery = usersRef.orderByChild("lastLoginAt").startAt(sevenDaysAgo);
        userActivityListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                updateStat(binding.recentActivityValue, snapshot.getChildrenCount());
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };
        userActivityQuery.addValueEventListener(userActivityListener);
    }

    private void loadRecentListings() {
        recentListingsQuery = carsRef.orderByChild("createdAt").limitToLast(5);
        recentListingsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<CarDomain> recent = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    CarDomain car = parseCar(child);
                    if (car != null) {
                        recent.add(car);
                    }
                }
                Collections.sort(recent, (a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                recentListingsAdapter.setItems(recent);
                binding.recentListingsEmptyView.setVisibility(recent.isEmpty() ? android.view.View.VISIBLE : android.view.View.GONE);
                if (recent.isEmpty()) {
                    binding.recentListingsEmptyView.setText("No recent listings yet.");
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                binding.recentListingsEmptyView.setVisibility(android.view.View.VISIBLE);
                binding.recentListingsEmptyView.setText("Failed to load listings.");
            }
        };
        recentListingsQuery.addValueEventListener(recentListingsListener);
    }

    private CarDomain parseCar(DataSnapshot snap) {
        if (snap == null) return null;
        CarDomain car = new CarDomain();
        car.setId(snap.getKey());
        car.setTitle(getString(snap, "title"));
        car.setDescription(getString(snap, "description"));
        car.setPicUrl(getString(snap, "picUrl"));
        car.setTotalCapacity(getInt(snap, "totalCapacity"));
        car.setEngineOutput(getInt(snap, "engineOutput"));
        car.setHighestSpeed(getInt(snap, "highestSpeed"));
        car.setPrice(getDouble(snap, "price"));
        car.setRating(getDouble(snap, "rating"));
        car.setStockQuantity(getInt(snap, "stockQuantity"));
        car.setTotalSold(getInt(snap, "totalSold"));
        car.setCreatedAt(getLong(snap, "createdAt"));
        car.setYear(getInt(snap, "year"));
        car.setMileage(getInt(snap, "mileage"));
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

    private int getInt(DataSnapshot snap, String key) {
        Object v = snap.child(key).getValue();
        if (v instanceof Number) return ((Number) v).intValue();
        if (v instanceof String) {
            try { return (int) Double.parseDouble(((String) v).trim().replace(",", "")); } catch (Exception ignored) {}
        }
        return 0;
    }

    private void updateStat(TextView view, long value) {
        view.setText(integerFormatter.format(value));
    }

    private void removeListener(DatabaseReference ref, ValueEventListener listener) {
        if (ref != null && listener != null) {
            ref.removeEventListener(listener);
        }
    }

    private void removeListener(Query query, ValueEventListener listener) {
        if (query != null && listener != null) {
            query.removeEventListener(listener);
        }
    }

    private void redirectToLogin() {
        Intent intent = new Intent(AdminActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
