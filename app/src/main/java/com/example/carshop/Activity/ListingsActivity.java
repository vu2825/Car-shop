package com.example.carshop.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.carshop.Adapter.CarsAdapter;
import com.example.carshop.Domain.CarDomain;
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
        listingsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                allListings.clear();
                for (DataSnapshot carSnapshot : snapshot.getChildren()) {
                    CarDomain car = carSnapshot.getValue(CarDomain.class);
                    if (car != null) {
                        car.setId(carSnapshot.getKey()); // Set the Firebase key as the car ID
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

    private void setupNavigation() {
        binding.backBtn.setOnClickListener(v -> finish());
        binding.addListingFab.setOnClickListener(v -> {
            // TODO: Navigate to an activity to add a new listing
            Toast.makeText(this, "Add new listing", Toast.LENGTH_SHORT).show();
        });

        binding.dashboardBtn.setOnClickListener(v -> startActivity(new Intent(this, AdminActivity.class)));
        binding.listingsBtn.setOnClickListener(v -> { /* Already here */ });
        binding.ordersBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, AdminOrdersActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
        });
        binding.usersBtn.setOnClickListener(v -> {
            Intent intent = new Intent(this, AdminUsersActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
        });
        binding.settingsBtn.setOnClickListener(v -> {
            // TODO: Navigate to Settings activity
            Toast.makeText(this, "Settings Clicked", Toast.LENGTH_SHORT).show();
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
