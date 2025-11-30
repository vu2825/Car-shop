package com.example.carshop.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.carshop.Data.NotificationRepository;
import com.example.carshop.Domain.UserProfile;
import com.example.carshop.R;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.FirebaseDatabase;

public class SignupActivity extends AppCompatActivity {
    private EditText nameEdt, phoneEdt, emailEdt, passEdt, confirmPassEdt;
    private Button signupBtn;
    private TextView loginBtn;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        mAuth = FirebaseAuth.getInstance();

        initView();
        setVariable();
    }

    private void initView() {
        nameEdt = findViewById(R.id.fullNameEdt);
        phoneEdt = findViewById(R.id.phoneEdt);
        emailEdt = findViewById(R.id.emailEdt);
        passEdt = findViewById(R.id.passwordEdt);
        confirmPassEdt = findViewById(R.id.confirmPasswordEdt);
        signupBtn = findViewById(R.id.signupBtn);
        loginBtn = findViewById(R.id.loginTxt);
    }

    private void setVariable() {
        signupBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Animation flash = AnimationUtils.loadAnimation(SignupActivity.this, R.anim.flash);
                v.startAnimation(flash);
                attemptSignup();
            }
        });

        loginBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Animation flash = AnimationUtils.loadAnimation(SignupActivity.this, R.anim.flash);
                v.startAnimation(flash);
                startActivity(new Intent(SignupActivity.this, LoginActivity.class));
            }
        });
    }

    private void attemptSignup() {
        String fullName = nameEdt.getText().toString().trim();
        String phone = phoneEdt.getText().toString().trim();
        String email = emailEdt.getText().toString().trim();
        String password = passEdt.getText().toString();
        String confirmPassword = confirmPassEdt.getText().toString();

        if (TextUtils.isEmpty(fullName) || TextUtils.isEmpty(email) || TextUtils.isEmpty(password) || TextUtils.isEmpty(confirmPassword)) {
            Toast.makeText(this, "Please fill all required fields.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Invalid email address.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (password.length() < 6) {
            Toast.makeText(this, "Password must be at least 6 characters.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!password.equals(confirmPassword)) {
            Toast.makeText(this, "Passwords do not match.", Toast.LENGTH_SHORT).show();
            return;
        }

        mAuth.createUserWithEmailAndPassword(email, password).addOnCompleteListener(new OnCompleteListener<AuthResult>() {
            @Override
            public void onComplete(@NonNull Task<AuthResult> task) {
                if (task.isSuccessful()) {
                    FirebaseUser user = task.getResult().getUser();
                    if (user == null) {
                        Toast.makeText(SignupActivity.this, "User session error.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    NotificationRepository.addNotification("New user signed up: " + email, "signup");
                    UserProfile profile = new UserProfile(fullName, email, phone, "", "", "");
                    profile.setRole("user");
                    FirebaseDatabase.getInstance().getReference("users")
                            .child(user.getUid())
                            .setValue(profile)
                            .addOnCompleteListener(profileTask -> {
                                if (profileTask.isSuccessful()) {
                                    Toast.makeText(SignupActivity.this, "Account created successfully", Toast.LENGTH_SHORT).show();
                                    startActivity(new Intent(SignupActivity.this, LoginActivity.class));
                                    finish();
                                } else {
                                    Toast.makeText(SignupActivity.this, "Failed to save profile.", Toast.LENGTH_SHORT).show();
                                }
                            });
                } else {
                    Toast.makeText(SignupActivity.this, "Authentication failed.", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }
}
