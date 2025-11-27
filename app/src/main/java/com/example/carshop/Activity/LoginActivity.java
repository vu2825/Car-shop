package com.example.carshop.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.CheckBox;
import android.content.SharedPreferences;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.carshop.Data.UserDataRepository;
import com.example.carshop.R;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.FirebaseDatabase;

public class LoginActivity extends AppCompatActivity {
    private static final String ADMIN_EMAIL = "admin@gmail.com";
    private EditText userEdt, passEdt;
    private Button loginBtn;
    private TextView signupBtn;
    private TextView forgotPasswordBtn;
    private FirebaseAuth mAuth;
    private CheckBox rememberMeChk;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();

        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        boolean remember = prefs.getBoolean("remember_me", false);
        FirebaseUser existing = mAuth.getCurrentUser();
        if (remember && existing != null) {
            startActivity(new Intent(LoginActivity.this, MainActivity.class));
            finish();
            return;
        }

        initView();
        setVariable();
    }

    private void initView() {
        userEdt = findViewById(R.id.emailEdt);
        passEdt = findViewById(R.id.passwordEdt);
        loginBtn = findViewById(R.id.loginBtn);
        signupBtn = findViewById(R.id.signupTxt);
        forgotPasswordBtn = findViewById(R.id.forgotPasswordBtn);
        rememberMeChk = findViewById(R.id.rememberMeChk);
    }

    private void setVariable() {
        loginBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Animation flash = AnimationUtils.loadAnimation(LoginActivity.this, R.anim.flash);
                v.startAnimation(flash);
                String email = userEdt.getText().toString().trim();
                String password = passEdt.getText().toString();

                if (!email.isEmpty() && !password.isEmpty()) {
                    mAuth.signInWithEmailAndPassword(email, password).addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                        @Override
                        public void onComplete(@NonNull Task<AuthResult> task) {
                            if (task.isSuccessful()) {
                                FirebaseUser firebaseUser = mAuth.getCurrentUser();
                                if (firebaseUser != null) {
                                    FirebaseDatabase.getInstance()
                                            .getReference("users")
                                            .child(firebaseUser.getUid())
                                            .child("lastLoginAt")
                                            .setValue(System.currentTimeMillis());
                                }
                                if (firebaseUser != null && firebaseUser.getEmail() != null
                                        && firebaseUser.getEmail().equalsIgnoreCase(ADMIN_EMAIL)) {
                                    Intent intent = new Intent(LoginActivity.this, AdminActivity.class);
                                    startActivity(intent);
                                    finish();
                                } else {
                                    // Start data synchronization after successful login
                                    UserDataRepository.startSync();
                                    SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
                                    prefs.edit().putBoolean("remember_me", rememberMeChk != null && rememberMeChk.isChecked()).apply();

                                    startActivity(new Intent(LoginActivity.this, MainActivity.class));
                                    finish();
                                }
                            } else {
                                Toast.makeText(LoginActivity.this, "Authentication failed.", Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                } else {
                    Toast.makeText(LoginActivity.this, "Please fill all the fields", Toast.LENGTH_SHORT).show();
                }
            }
        });

        forgotPasswordBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(LoginActivity.this, R.anim.flash);
            v.startAnimation(flash);
            startActivity(new Intent(LoginActivity.this, ResetPasswordActivity.class));
        });

        signupBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Animation flash = AnimationUtils.loadAnimation(LoginActivity.this, R.anim.flash);
                v.startAnimation(flash);
                startActivity(new Intent(LoginActivity.this, SignupActivity.class));
            }
        });
    }
}
