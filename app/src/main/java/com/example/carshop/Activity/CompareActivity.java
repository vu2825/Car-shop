package com.example.carshop.Activity;

import android.os.Bundle;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;

import com.bumptech.glide.Glide;
import com.example.carshop.Domain.CarDomain;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityCompareBinding;

import java.text.NumberFormat;
import java.util.Locale;

public class CompareActivity extends BaseActivity {
    private ActivityCompareBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCompareBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        CarDomain left = (CarDomain) getIntent().getSerializableExtra("car1");
        CarDomain right = (CarDomain) getIntent().getSerializableExtra("car2");

        if (left != null && right != null) {
            bindCarLeft(left);
            bindCarRight(right);
        }

        binding.compareBackBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            finish();
        });
    }

    private void bindCarLeft(CarDomain car) {
        binding.leftTitle.setText(car.getTitle());
        binding.leftPrice.setText("VND " + NumberFormat.getNumberInstance(new Locale("vi","VN")).format(car.getPrice()));
        binding.leftCapacity.setText(car.getTotalCapacity() + " seats");
        binding.leftSpeed.setText(car.getHighestSpeed() + " KM/H");
        binding.leftEngine.setText(car.getEngineOutput() + " HP");
        binding.leftRating.setText(String.format(Locale.US, "%.1f", car.getRating()));
        Glide.with(this).load(car.getPicUrl()).into(binding.leftPic);
    }

    private void bindCarRight(CarDomain car) {
        binding.rightTitle.setText(car.getTitle());
        binding.rightPrice.setText("VND " + NumberFormat.getNumberInstance(new Locale("vi","VN")).format(car.getPrice()));
        binding.rightCapacity.setText(car.getTotalCapacity() + " seats");
        binding.rightSpeed.setText(car.getHighestSpeed() + " KM/H");
        binding.rightEngine.setText(car.getEngineOutput() + " HP");
        binding.rightRating.setText(String.format(Locale.US, "%.1f", car.getRating()));
        Glide.with(this).load(car.getPicUrl()).into(binding.rightPic);
    }
}
