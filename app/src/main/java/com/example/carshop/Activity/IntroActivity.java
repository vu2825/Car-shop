package com.example.carshop.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;

import com.example.carshop.R;
import com.example.carshop.databinding.ActivityIntroBinding;

public class IntroActivity extends BaseActivity {
    ActivityIntroBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityIntroBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.startBtn.setOnClickListener(v -> {
            // Load animation
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);

            // chạy animation trên nút
            binding.startBtn.startAnimation(flash);

            // đợi animation chạy xong rồi mới chuyển Activity
            flash.setAnimationListener(new Animation.AnimationListener() {
                @Override
                public void onAnimationStart(Animation animation) {}

                @Override
                public void onAnimationEnd(Animation animation) {
                    startActivity(new Intent(IntroActivity.this, MainActivity.class));
                    finish(); // đóng IntroActivity
                }

                @Override
                public void onAnimationRepeat(Animation animation) {}
            });
        });
    }
}
