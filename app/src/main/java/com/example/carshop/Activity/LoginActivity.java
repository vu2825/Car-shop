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

import com.example.carshop.Data.NotificationRepository;
import com.example.carshop.Data.UserDataRepository;
import com.example.carshop.R;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class LoginActivity extends AppCompatActivity {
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
            FirebaseDatabase db = FirebaseDatabase.getInstance();
            db.getReference("users").child(existing.getUid()).child("role")
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            String role = null;
                            if(snapshot.exists()) {
                                role = snapshot.getValue(String.class);
                            }

                            if ("admin".equalsIgnoreCase(role) || "super_admin".equalsIgnoreCase(role)) {
                                Intent intent = new Intent(LoginActivity.this, AdminActivity.class);
                                startActivity(intent);
                                finish();
                            } else {
                                startActivity(new Intent(LoginActivity.this, MainActivity.class));
                                finish();
                            }
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                             startActivity(new Intent(LoginActivity.this, MainActivity.class));
                             finish();
                        }
                    });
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
                                    NotificationRepository.addNotification("User " + firebaseUser.getEmail() + " logged in", "login");
                                    FirebaseDatabase.getInstance()
                                            .getReference("users")
                                            .child(firebaseUser.getUid())
                                            .child("lastLoginAt")
                                            .setValue(System.currentTimeMillis());
                                }
                                if (firebaseUser != null) {
                                    FirebaseDatabase db = FirebaseDatabase.getInstance();
                                    db.getReference("users").child(firebaseUser.getUid()).child("role")
                                            .addListenerForSingleValueEvent(new ValueEventListener() {
                                                @Override
                                                public void onDataChange(@NonNull DataSnapshot snapshot) {
                                                    String role = null;
                                                    if(snapshot.exists()){
                                                        role = snapshot.getValue(String.class);
                                                    }

                                                    SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
                                                    prefs.edit().putBoolean("remember_me", rememberMeChk != null && rememberMeChk.isChecked()).apply();

                                                    if ("admin".equalsIgnoreCase(role) || "super_admin".equalsIgnoreCase(role)) {
                                                        Intent intent = new Intent(LoginActivity.this, AdminActivity.class);
                                                        startActivity(intent);
                                                        finish();
                                                    } else {
                                                        UserDataRepository.startSync();
                                                        startActivity(new Intent(LoginActivity.this, MainActivity.class));
                                                        finish();
                                                    }
                                                }

                                                @Override
                                                public void onCancelled(@NonNull DatabaseError error) {
                                                    Toast.makeText(LoginActivity.this, "Authentication failed.", Toast.LENGTH_SHORT).show();
                                                }
                                            });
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
