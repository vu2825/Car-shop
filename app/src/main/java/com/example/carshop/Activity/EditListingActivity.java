package com.example.carshop.Activity;

import android.os.Bundle;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.carshop.Domain.CarDomain;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityEditListingBinding;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class EditListingActivity extends AppCompatActivity {
    private ActivityEditListingBinding binding;
    private CarDomain car;
    private DatabaseReference carsRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEditListingBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Get car from intent
        car = (CarDomain) getIntent().getSerializableExtra("car");
        if (car == null) {
            Toast.makeText(this, "Error loading car data", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        carsRef = FirebaseDatabase.getInstance().getReference("Cars");

        loadCarData();
        setupClickListeners();

        ViewGroup.MarginLayoutParams saveChangesBtnParams = (ViewGroup.MarginLayoutParams) binding.saveChangesBtn.getLayoutParams();
        int initialBottomMarginSaveChangesBtn = saveChangesBtnParams.bottomMargin; // Store the initial bottom margin
        ViewCompat.setOnApplyWindowInsetsListener(binding.saveChangesBtn, (v, insets) -> {
            int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;

            saveChangesBtnParams.bottomMargin = initialBottomMarginSaveChangesBtn + bottomInset;
            binding.saveChangesBtn.setLayoutParams(saveChangesBtnParams);

            return insets;
        });

        ViewGroup.MarginLayoutParams deleteBtnParams = (ViewGroup.MarginLayoutParams) binding.deleteBtn.getLayoutParams();
        int initialBottomMarginDeleteBtn = deleteBtnParams.bottomMargin; // Store the initial bottom margin
        ViewCompat.setOnApplyWindowInsetsListener(binding.deleteBtn, (v, insets) -> {
            int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;

            deleteBtnParams.bottomMargin = initialBottomMarginDeleteBtn + bottomInset;
            binding.deleteBtn.setLayoutParams(deleteBtnParams);

            return insets;
        });
    }

    private void loadCarData() {
        // Parse title to extract make and model if possible
        // For now, we'll use the title as is and let admin edit
        String title = car.getTitle() != null ? car.getTitle() : "";
        String[] parts = title.split(" ", 2);

        if (parts.length >= 1) {
            binding.makeEdt.setText(parts[0]);
        }
        if (parts.length >= 2) {
            binding.modelEdt.setText(parts[1]);
        }

        // Set other fields
        binding.descriptionEdt.setText(car.getDescription() == null ? "" : car.getDescription());
        binding.capacityEdt.setText(String.valueOf(car.getTotalCapacity()));
        binding.speedEdt.setText(String.valueOf(car.getHighestSpeed()));
        binding.engineEdt.setText(String.valueOf(car.getEngineOutput()));
        binding.priceEdt.setText(String.valueOf(car.getPrice()));
        binding.stockEdt.setText(String.valueOf(car.getStockQuantity()));
    }

    private void setupClickListeners() {
        binding.backBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            finish();
        });

        binding.saveChangesBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            saveChanges();
        });

        binding.deleteBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            deleteListing();
        });
    }

    private void saveChanges() {
        if (car == null || car.getId() == null) {
            Toast.makeText(this, "Error: Car ID not found", Toast.LENGTH_SHORT).show();
            return;
        }

        // Get values from EditTexts
        String make = binding.makeEdt.getText().toString().trim();
        String model = binding.modelEdt.getText().toString().trim();
        String description = binding.descriptionEdt.getText().toString().trim();
        String capacityStr = binding.capacityEdt.getText().toString().trim();
        String speedStr = binding.speedEdt.getText().toString().trim();
        String engineStr = binding.engineEdt.getText().toString().trim();
        String priceStr = binding.priceEdt.getText().toString().trim();
        String stockStr = binding.stockEdt.getText().toString().trim();

        // Validate required fields
        if (make.isEmpty() || model.isEmpty() || description.isEmpty() || capacityStr.isEmpty() || speedStr.isEmpty() || engineStr.isEmpty() || priceStr.isEmpty() || stockStr.isEmpty()) {
            Toast.makeText(this, "Please fill in all required fields", Toast.LENGTH_SHORT).show();
            return;
        }

        // Update car object
        car.setTitle(make + " " + model);

        try {
            car.setDescription(description);
            car.setTotalCapacity(Integer.parseInt(capacityStr));
            car.setHighestSpeed(Integer.parseInt(speedStr));
            car.setEngineOutput(Integer.parseInt(engineStr));
            car.setPrice(Double.parseDouble(priceStr));
            car.setStockQuantity(Integer.parseInt(stockStr));
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid number format", Toast.LENGTH_SHORT).show();
            return;
        }

        // Save to Firebase
        DatabaseReference carRef = carsRef.child(car.getId());
        carRef.setValue(car)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Listing updated successfully", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to update listing: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void deleteListing() {
        if (car == null || car.getId() == null) {
            Toast.makeText(this, "Error: Car ID not found", Toast.LENGTH_SHORT).show();
            return;
        }

        DatabaseReference carRef = carsRef.child(car.getId());
        carRef.removeValue()
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Listing deleted successfully", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Failed to delete listing: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}
