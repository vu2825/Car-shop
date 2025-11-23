package com.example.carshop.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;

import com.example.carshop.R;

public class IntroActivity extends AppCompatActivity {
    private AppCompatButton loginBtn, signupBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_intro);

        initView();
        setVariable();
    }

    private void initView() {
        loginBtn = findViewById(R.id.loginBtn);
        signupBtn = findViewById(R.id.signupBtn);
    }

    private void setVariable() {
        loginBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(IntroActivity.this, R.anim.flash);
            v.startAnimation(flash);
            startActivity(new Intent(IntroActivity.this, LoginActivity.class));
        });

        signupBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(IntroActivity.this, R.anim.flash);
            v.startAnimation(flash);
            startActivity(new Intent(IntroActivity.this, SignupActivity.class));
        });
    }
}
