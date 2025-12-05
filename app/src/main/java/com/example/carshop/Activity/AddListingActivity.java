package com.example.carshop.Activity;

import android.os.Bundle;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Toast;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.carshop.Domain.CarDomain;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityAddListingBinding;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class AddListingActivity extends BaseActivity {
    private ActivityAddListingBinding binding;
    private DatabaseReference carsRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddListingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        carsRef = FirebaseDatabase.getInstance().getReference("Cars");

        setupClickListeners();

        // Apply window insets to addListingBtn
        ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) binding.addListingBtn.getLayoutParams();
        int initialBottomMargin = params.bottomMargin; // Store the initial bottom margin
        ViewCompat.setOnApplyWindowInsetsListener(binding.addListingBtn, (v, insets) -> {
            int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;

            params.bottomMargin = initialBottomMargin + bottomInset;
            binding.addListingBtn.setLayoutParams(params);

            return insets;
        });
    }

    private void setupClickListeners() {
        binding.backBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            finish();
        });
        binding.addListingBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            addListing();
        });
    }

    private void addListing() {
        String make = binding.makeEdt.getText().toString().trim();
        String model = binding.modelEdt.getText().toString().trim();
        String description = binding.descriptionEdt.getText().toString().trim();
        String stockStr = binding.stockEdt.getText().toString().trim();
        String capacityStr = binding.capacityEdt.getText().toString().trim();
        String speedStr = binding.speedEdt.getText().toString().trim();
        String engineStr = binding.engineEdt.getText().toString().trim();
        String priceStr = binding.priceEdt.getText().toString().trim();

        if (make.isEmpty() || model.isEmpty() || description.isEmpty() || stockStr.isEmpty() || capacityStr.isEmpty() || speedStr.isEmpty() || engineStr.isEmpty() || priceStr.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        String id = carsRef.push().getKey();
        if (id == null) {
            Toast.makeText(this, "Failed to create new listing entry", Toast.LENGTH_SHORT).show();
            return;
        }

        CarDomain car = new CarDomain();
        car.setId(id);
        car.setTitle(make + " " + model);
        int stock;
        int capacity;
        int speed;
        int engine;
        try {
            stock = Integer.parseInt(stockStr);
            capacity = Integer.parseInt(capacityStr);
            speed = Integer.parseInt(speedStr);
            engine = Integer.parseInt(engineStr);
            car.setPrice(Double.parseDouble(priceStr));
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid number format for stock, capacity, speed, engine, or price", Toast.LENGTH_SHORT).show();
            return;
        }

        // Set default values for optional fields
        car.setDescription(description);
        car.setPicUrl(""); // Can be added later
        car.setTotalCapacity(capacity);
        car.setEngineOutput(engine);
        car.setHighestSpeed(speed);
        car.setRating(0.0); // Default rating
        car.setStockQuantity(stock);
        car.setTotalSold(0);
        car.setCreatedAt(System.currentTimeMillis());

        carsRef.child(id).setValue(car).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(AddListingActivity.this, "Listing added successfully", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(AddListingActivity.this, "Failed to add listing", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
