package com.example.carshop.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.carshop.Adapter.AdminOrdersAdapter;
import com.example.carshop.Data.OrderRepository;
import com.example.carshop.Domain.OrderDomain;
import com.example.carshop.Domain.OrderStatus;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityAdminBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AdminActivity extends BaseActivity implements AdminOrdersAdapter.OnAdminOrderActionListener {
    public static final String ADMIN_EMAIL = "admin@gmail.com";

    private ActivityAdminBinding binding;
    private FirebaseAuth auth;
    private AdminOrdersAdapter adapter;
    private DatabaseReference ordersRef;
    private ValueEventListener ordersListener;
    private final List<OrderDomain> allOrders = new ArrayList<>();
    private String statusFilter = "ALL";

    private final String[] statusValues = new String[]{
            "ALL",
            OrderStatus.PLACED,
            OrderStatus.PROCESSING,
            OrderStatus.SHIPPING,
            OrderStatus.DELIVERED,
            OrderStatus.CANCELLED
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        auth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null || currentUser.getEmail() == null || !currentUser.getEmail().equalsIgnoreCase(ADMIN_EMAIL)) {
            redirectToLogin();
            return;
        }

        setupRecycler();
        setupFilterSpinner();
        setupClicks();
        listenForOrders();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (ordersRef != null && ordersListener != null) {
            ordersRef.removeEventListener(ordersListener);
        }
    }

    private void setupRecycler() {
        adapter = new AdminOrdersAdapter(this);
        binding.adminOrdersRecycler.setLayoutManager(new LinearLayoutManager(this));
        binding.adminOrdersRecycler.setAdapter(adapter);
    }

    private void setupFilterSpinner() {
        ArrayAdapter<CharSequence> spinnerAdapter = ArrayAdapter.createFromResource(
                this,
                R.array.order_filter_labels,
                android.R.layout.simple_spinner_item
        );
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.statusFilterSpinner.setAdapter(spinnerAdapter);
        binding.statusFilterSpinner.setSelection(0);
        binding.statusFilterSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < statusValues.length) {
                    statusFilter = statusValues[position];
                    applyFilter();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupClicks() {
        binding.adminBackBtn.setOnClickListener(v -> finish());
        binding.adminLogoutBtn.setOnClickListener(v -> {
            auth.signOut();
            redirectToLogin();
        });
        binding.clearFilterBtn.setOnClickListener(v -> {
            statusFilter = "ALL";
            binding.statusFilterSpinner.setSelection(0);
            applyFilter();
        });
    }

    private void listenForOrders() {
        binding.adminProgress.setVisibility(View.VISIBLE);
        binding.adminEmptyView.setVisibility(View.GONE);
        ordersRef = database.getReference("orders");
        ordersListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                allOrders.clear();
                for (DataSnapshot child : snapshot.getChildren()) {
                    OrderDomain order = child.getValue(OrderDomain.class);
                    if (order != null) {
                        allOrders.add(order);
                    }
                }
                Collections.sort(allOrders, (a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                binding.adminProgress.setVisibility(View.GONE);
                applyFilter();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                binding.adminProgress.setVisibility(View.GONE);
                Toast.makeText(AdminActivity.this, "Failed to load orders", Toast.LENGTH_SHORT).show();
            }
        };
        ordersRef.addValueEventListener(ordersListener);
    }

    private void applyFilter() {
        List<OrderDomain> filtered = new ArrayList<>();
        for (OrderDomain order : allOrders) {
            if ("ALL".equals(statusFilter)) {
                filtered.add(order);
            } else if (order.getStatus() != null && order.getStatus().equalsIgnoreCase(statusFilter)) {
                filtered.add(order);
            }
        }
        adapter.setItems(filtered);
        binding.adminEmptyView.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void redirectToLogin() {
        Intent intent = new Intent(AdminActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public void onStatusChangeRequested(OrderDomain order, String newStatus) {
        if (order == null || order.getId() == null) return;
        if (order.getStatus() != null && order.getStatus().equalsIgnoreCase(newStatus)) {
            Toast.makeText(this, "Order already in this status", Toast.LENGTH_SHORT).show();
            return;
        }

        binding.adminProgress.setVisibility(View.VISIBLE);
        OrderRepository.updateStatus(order.getId(), newStatus, new OrderRepository.OrderOperationCallback() {
            @Override
            public void onSuccess() {
                binding.adminProgress.setVisibility(View.GONE);
                Toast.makeText(AdminActivity.this, "Status updated", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String message) {
                binding.adminProgress.setVisibility(View.GONE);
                Toast.makeText(AdminActivity.this, "Failed: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }
}

