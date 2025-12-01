package com.example.carshop.Activity;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.carshop.Adapter.AdminOrdersAdapter;
import com.example.carshop.Data.OrderRepository;
import com.example.carshop.Domain.CartDomain;
import com.example.carshop.Domain.OrderDomain;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityAdminOrdersBinding;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class AdminOrdersActivity extends BaseActivity implements AdminOrdersAdapter.OnAdminOrderActionListener {

    private ActivityAdminOrdersBinding binding;
    private AdminOrdersAdapter adapter;
    private DatabaseReference ordersRef;
    private ValueEventListener ordersListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminOrdersBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ordersRef = database.getReference("orders");

        setupRecycler();
        setupToolbar();
        setupBottomNavigation();
        listenForOrders();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (ordersRef != null && ordersListener != null) {
            ordersRef.removeEventListener(ordersListener);
        }
    }

    private void setupToolbar() {
        binding.backBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            finish();
        });
        binding.adminOrdersTitle.setText("Orders");
    }

    private void setupRecycler() {
        adapter = new AdminOrdersAdapter(this);
        binding.adminOrdersRecycler.setLayoutManager(new LinearLayoutManager(this));
        binding.adminOrdersRecycler.setAdapter(adapter);
    }

    private void listenForOrders() {
        binding.adminOrdersProgress.setVisibility(View.VISIBLE);
        ordersListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<OrderDomain> orders = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    OrderDomain order = child.getValue(OrderDomain.class);
                    if (order != null) {
                        orders.add(order);
                    }
                }
                Collections.sort(orders, (a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                adapter.setItems(orders);
                binding.adminOrdersProgress.setVisibility(View.GONE);
                binding.adminOrdersEmptyView.setVisibility(orders.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                binding.adminOrdersProgress.setVisibility(View.GONE);
                Toast.makeText(AdminOrdersActivity.this, "Failed to load orders", Toast.LENGTH_SHORT).show();
            }
        };
        ordersRef.addValueEventListener(ordersListener);
    }

    private void setupBottomNavigation() {
        binding.dashboardBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            navigate(AdminActivity.class);
        });
        binding.listingsBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            navigate(ListingsActivity.class);
        });
        binding.ordersBtn.setOnClickListener(v -> {
            // Already here
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
        });
        binding.usersBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            navigate(AdminUsersActivity.class);
        });
        binding.settingsBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            startActivity(new Intent(this, AdminSettingsActivity.class));
        });
    }

    private void navigate(Class<?> destination) {
        Intent intent = new Intent(this, destination);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public void onStatusChangeRequested(OrderDomain order, String newStatus) {
        if (order == null || order.getId() == null) {
            Toast.makeText(this, "Order information missing", Toast.LENGTH_SHORT).show();
            return;
        }
        binding.adminOrdersProgress.setVisibility(View.VISIBLE);
        OrderRepository.updateStatus(order.getId(), newStatus, new OrderRepository.OrderOperationCallback() {
            @Override
            public void onSuccess() {
                binding.adminOrdersProgress.setVisibility(View.GONE);
                Toast.makeText(AdminOrdersActivity.this, "Status updated", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String message) {
                binding.adminOrdersProgress.setVisibility(View.GONE);
                Toast.makeText(AdminOrdersActivity.this, "Failed: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onOrderSelected(OrderDomain order) {
        showOrderDetails(order);
    }

    private void showOrderDetails(OrderDomain order) {
        if (order == null) return;
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_admin_order_details, null);

        TextView orderIdTxt = dialogView.findViewById(R.id.detailOrderIdValue);
        TextView nameTxt = dialogView.findViewById(R.id.detailCustomerName);
        TextView emailTxt = dialogView.findViewById(R.id.detailCustomerEmail);
        TextView phoneTxt = dialogView.findViewById(R.id.detailCustomerPhone);
        TextView addressTxt = dialogView.findViewById(R.id.detailAddress);
        TextView postalTxt = dialogView.findViewById(R.id.detailPostalCode);
        TextView noteTxt = dialogView.findViewById(R.id.detailNote);
        TextView itemsTxt = dialogView.findViewById(R.id.detailItems);

        orderIdTxt.setText(formatOrderId(order.getId()));
        nameTxt.setText(safeText(order.getFullName(), "No name provided"));
        emailTxt.setText(safeText(order.getUserEmail(), "No email provided"));
        phoneTxt.setText(safeText(order.getPhone(), "No phone number"));
        addressTxt.setText(safeText(order.getAddress(), "No address provided"));
        postalTxt.setText("Postal code: " + safeText(order.getPostalCode(), "N/A"));
        noteTxt.setText("Note: " + safeText(order.getNote(), "No additional notes"));
        itemsTxt.setText(buildItemSummary(order));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setPositiveButton("Close", null)
                .create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.show();
    }

    private String safeText(String value, String fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        return value.trim();
    }

    private String buildItemSummary(OrderDomain order) {
        if (order.getItems() == null || order.getItems().isEmpty()) {
            return "No items in this order";
        }
        ArrayList<String> parts = new ArrayList<>();
        for (CartDomain cartItem : order.getItems()) {
            if (cartItem.getCar() == null) continue;
            String title = safeText(cartItem.getCar().getTitle(), "Car");
            parts.add(String.format(Locale.getDefault(), "%d × %s", cartItem.getQuantity(), title));
        }
        return TextUtils.join("\n", parts);
    }

    private String formatOrderId(String orderId) {
        if (orderId == null || orderId.length() <= 6) {
            return "Order " + (orderId == null ? "" : "#" + orderId);
        }
        String suffix = orderId.substring(orderId.length() - 6);
        return "Order #" + suffix.toUpperCase(Locale.US);
    }
}
