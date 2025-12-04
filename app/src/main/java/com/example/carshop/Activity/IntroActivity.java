package com.example.carshop.Activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatButton;

import com.example.carshop.Data.UserDataRepository;
import com.example.carshop.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class IntroActivity extends AppCompatActivity {
    private AppCompatButton loginBtn, signupBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        boolean remember = prefs.getBoolean("remember_me", false);
        FirebaseUser existing = FirebaseAuth.getInstance().getCurrentUser();
        if (remember && existing != null) {
            FirebaseDatabase db = FirebaseDatabase.getInstance();
            db.getReference("users").child(existing.getUid()).child("role")
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(DataSnapshot snapshot) {
                            String role = null;
                            if (snapshot.exists()) {
                                role = snapshot.getValue(String.class);
                            }
                            if ("admin".equalsIgnoreCase(role) || "super_admin".equalsIgnoreCase(role)) {
                                startActivity(new Intent(IntroActivity.this, AdminActivity.class));
                            } else {
                                UserDataRepository.startSync();
                                startActivity(new Intent(IntroActivity.this, MainActivity.class));
                            }
                            finish();
                        }

                        @Override
                        public void onCancelled(DatabaseError error) {
                            startActivity(new Intent(IntroActivity.this, MainActivity.class));
                            finish();
                        }
                    });
            return;
        }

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
