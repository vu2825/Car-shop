package com.example.carshop.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.carshop.Adapter.CarsAdapter;
import com.example.carshop.Domain.CarDomain;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityListingsBinding;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;

public class ListingsActivity extends BaseActivity {
    private ActivityListingsBinding binding;
    private CarsAdapter adapter;
    private ArrayList<CarDomain> allListings = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityListingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        applyBottomNavigationInsets(binding.adminBottomNav);
        setupRecyclerView();
        loadListings();
        setupNavigation();
        setupSearch();
    }

    private void setupRecyclerView() {
        adapter = new CarsAdapter(new ArrayList<>());
        adapter.setOnItemClickListener(car -> {
            Intent intent = new Intent(ListingsActivity.this, EditListingActivity.class);
            intent.putExtra("car", car);
            startActivity(intent);
        });
        binding.listingsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        binding.listingsRecyclerView.setAdapter(adapter);
    }

    private void loadListings() {
        DatabaseReference listingsRef = FirebaseDatabase.getInstance().getReference("Cars");
        listingsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                allListings.clear();
                for (DataSnapshot carSnapshot : snapshot.getChildren()) {
                    CarDomain car = parseCar(carSnapshot);
                    if (car != null) {
                        allListings.add(car);
                    }
                }
                adapter.setItems(allListings);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ListingsActivity.this, "Failed to load listings.", Toast.LENGTH_SHORT).show();
            }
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

    private void setupNavigation() {
        binding.backBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            finish();
        });
        binding.addListingFab.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            startActivity(new Intent(ListingsActivity.this, AddListingActivity.class));
        });

        binding.dashboardBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            startActivity(new Intent(this, AdminActivity.class));
        });
        binding.listingsBtn.setOnClickListener(v -> {
            /* Already here */
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
        });
        binding.ordersBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            Intent intent = new Intent(this, AdminOrdersActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
        });
        binding.usersBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            Intent intent = new Intent(this, AdminUsersActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
        });
        binding.settingsBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            startActivity(new Intent(this, AdminSettingsActivity.class));
        });
    }

    private void setupSearch() {
        binding.searchListingsEdt.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filter(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });
    }

    private void filter(String text) {
        ArrayList<CarDomain> filteredList = new ArrayList<>();
        for (CarDomain item : allListings) {
            if (item.getTitle().toLowerCase().contains(text.toLowerCase())) {
                filteredList.add(item);
            }
        }
        adapter.setItems(filteredList);
    }
}
