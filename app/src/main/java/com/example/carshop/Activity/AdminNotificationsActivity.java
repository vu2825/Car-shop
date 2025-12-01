package com.example.carshop.Activity;

import android.os.Bundle;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.carshop.Adapter.NotificationsAdapter;
import com.example.carshop.Domain.Notification;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityAdminNotificationsBinding;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AdminNotificationsActivity extends AppCompatActivity {

    private ActivityAdminNotificationsBinding binding;
    private NotificationsAdapter adapter;
    private List<Notification> notificationList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminNotificationsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.backBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            finish();
        });

        setupRecyclerView();
        loadNotifications();
    }

    private void setupRecyclerView() {
        adapter = new NotificationsAdapter(notificationList);
        binding.notificationsRecycler.setLayoutManager(new LinearLayoutManager(this));
        binding.notificationsRecycler.setAdapter(adapter);
    }

    private void loadNotifications() {
        FirebaseDatabase.getInstance().getReference("notifications")
                .orderByChild("timestamp")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        notificationList.clear();
                        for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                            Notification notification = dataSnapshot.getValue(Notification.class);
                            if (notification != null) {
                                notificationList.add(notification);
                            }
                        }
                        Collections.reverse(notificationList);
                        adapter.notifyDataSetChanged();
                        binding.emptyView.setVisibility(notificationList.isEmpty() ? View.VISIBLE : View.GONE);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        binding.emptyView.setText("Failed to load notifications.");
                        binding.emptyView.setVisibility(View.VISIBLE);
                    }
                });
    }
}
