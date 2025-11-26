package com.example.carshop.Activity;

import android.os.Bundle;

import com.example.carshop.databinding.ActivityAdminAccountInfoBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class AdminAccountInfoActivity extends BaseActivity {

    private ActivityAdminAccountInfoBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminAccountInfoBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.backBtn.setOnClickListener(v -> finish());

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String email = user != null ? user.getEmail() : null;
        binding.adminEmailTxt.setText(email != null ? email : "N/A");
        binding.adminPasswordTxt.setText("Hidden");
    }
}
