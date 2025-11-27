package com.example.carshop.Activity;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.carshop.Adapter.OrdersAdapter;
import com.example.carshop.Data.OrderRepository;
import com.example.carshop.Domain.CartDomain;
import com.example.carshop.Domain.OrderDomain;
import com.example.carshop.Domain.OrderStatus;
import com.example.carshop.Manager.CartManager;
import com.example.carshop.Manager.FavoritesManager;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityHistoryBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class HistoryActivity extends BaseActivity implements OrdersAdapter.OnOrderActionListener {
    private ActivityHistoryBinding binding;
    private OrdersAdapter ordersAdapter;
    private DatabaseReference ordersRef;
    private ValueEventListener ordersListener;
    private Query ordersQuery;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHistoryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        auth = FirebaseAuth.getInstance();
        FirebaseUser currentUser = auth.getCurrentUser();
        if (currentUser == null) {
            redirectToLogin();
            return;
        }

        setupRecycler();
        binding.historyBackBtn.setOnClickListener(v -> finish());
        setupBottomNavigation();
        listenForOrders(currentUser.getUid());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (ordersQuery != null && ordersListener != null) {
            ordersQuery.removeEventListener(ordersListener);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateBottomNavigationBadges();
    }

    private void setupRecycler() {
        ordersAdapter = new OrdersAdapter(this);
        binding.ordersRecycler.setLayoutManager(new LinearLayoutManager(this));
        binding.ordersRecycler.setAdapter(ordersAdapter);
    }

    private void listenForOrders(String userId) {
        binding.historyProgress.setVisibility(View.VISIBLE);
        ordersRef = database.getReference("orders");
        ordersQuery = ordersRef.orderByChild("userId").equalTo(userId);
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
                ordersAdapter.setItems(orders);
                binding.historyProgress.setVisibility(View.GONE);
                binding.historyEmptyView.setVisibility(orders.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                binding.historyProgress.setVisibility(View.GONE);
                Toast.makeText(HistoryActivity.this, "Failed to load orders", Toast.LENGTH_SHORT).show();
            }
        };
        ordersQuery.addValueEventListener(ordersListener);
    }

    private void setupBottomNavigation() {
        findViewById(R.id.homeBtn).setOnClickListener(v -> {
            Intent intent = new Intent(HistoryActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });

        findViewById(R.id.favoritesBtn).setOnClickListener(v -> startActivity(new Intent(HistoryActivity.this, FavoritesActivity.class)));
        findViewById(R.id.cartBtn).setOnClickListener(v -> startActivity(new Intent(HistoryActivity.this, CartActivity.class)));
        findViewById(R.id.historyBtn).setOnClickListener(v -> {
            // already here
        });
        findViewById(R.id.profileBtn).setOnClickListener(v -> startActivity(new Intent(HistoryActivity.this, ProfileActivity.class)));

        updateBottomNavigationBadges();
    }

    private void updateBottomNavigationBadges() {
        FavoritesManager favoritesManager = FavoritesManager.getInstance();
        CartManager cartManager = CartManager.getInstance();

        TextView favoritesBadge = findViewById(R.id.favoritesBadge);
        TextView cartBadge = findViewById(R.id.cartBadge);

        if (favoritesBadge != null) {
            int favoritesCount = favoritesManager.getCount();
            favoritesBadge.setVisibility(favoritesCount > 0 ? View.VISIBLE : View.GONE);
            if (favoritesCount > 0) {
                favoritesBadge.setText(String.valueOf(favoritesCount));
            }
        }

        if (cartBadge != null) {
            int cartCount = 0;
            for (CartDomain item : cartManager.getCartItems()) {
                cartCount += item.getQuantity();
            }
            cartBadge.setVisibility(cartCount > 0 ? View.VISIBLE : View.GONE);
            if (cartCount > 0) {
                cartBadge.setText(String.valueOf(cartCount));
            }
        }
    }

    private void redirectToLogin() {
        Intent intent = new Intent(HistoryActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    public void onReviewRequested(OrderDomain order) {
        if (order == null || order.getId() == null) return;
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_order_review, null);
        RatingBar ratingBar = dialogView.findViewById(R.id.reviewDialogRating);
        EditText commentInput = dialogView.findViewById(R.id.reviewDialogComment);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setPositiveButton("Submit", null)
                .setNegativeButton("Cancel", (d, w) -> d.dismiss())
                .create();

        dialog.setOnShowListener(d -> {
            android.widget.Button submitBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            submitBtn.setOnClickListener(v -> {
                float rating = ratingBar.getRating();
                if (rating <= 0) {
                    Toast.makeText(HistoryActivity.this, "Please provide a rating", Toast.LENGTH_SHORT).show();
                    return;
                }
                submitBtn.setEnabled(false);
                OrderRepository.saveReview(order.getId(), rating, commentInput.getText().toString().trim(), new OrderRepository.OrderOperationCallback() {
                    @Override
                    public void onSuccess() {
                        Toast.makeText(HistoryActivity.this, "Review submitted", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    }

                    @Override
                    public void onError(String message) {
                        submitBtn.setEnabled(true);
                        Toast.makeText(HistoryActivity.this, "Failed: " + message, Toast.LENGTH_SHORT).show();
                    }
                });
            });
            android.widget.Button negative = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
            android.widget.Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            if (negative != null) negative.setTextColor(android.graphics.Color.parseColor("#E53935"));
            if (positive != null) positive.setTextColor(android.graphics.Color.parseColor("#4CAF50"));
        });
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }
        dialog.show();
    }

    @Override
    public void onBuyAgain(OrderDomain order) {
        if (order == null || order.getItems() == null) return;
        CartManager cartManager = CartManager.getInstance();
        for (CartDomain item : order.getItems()) {
            if (item.getCar() == null) continue;
            cartManager.addToCart(item.getCar(), item.getQuantity());
        }
        Toast.makeText(this, "Items added to cart", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(HistoryActivity.this, CartActivity.class));
    }

    @Override
    public void onChangeAddress(OrderDomain order) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_delivery_info, null);

        final EditText fullNameEdt = dialogView.findViewById(R.id.fullNameEdt);
        final EditText phoneEdt = dialogView.findViewById(R.id.phoneEdt);
        final EditText addressEdt = dialogView.findViewById(R.id.addressEdt);
        final EditText postalCodeEdt = dialogView.findViewById(R.id.postalCodeEdt);
        final EditText noteEdt = dialogView.findViewById(R.id.noteEdt);

        fullNameEdt.setText(order.getFullName());
        phoneEdt.setText(order.getPhone());
        addressEdt.setText(order.getAddress());
        postalCodeEdt.setText(order.getPostalCode());
        noteEdt.setText(order.getNote());

        AlertDialog addressDialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setPositiveButton("Confirm", (d, w) -> {
                    String fullName = fullNameEdt.getText().toString().trim();
                    String phone = phoneEdt.getText().toString().trim();
                    String address = addressEdt.getText().toString().trim();
                    String postalCode = postalCodeEdt.getText().toString().trim();
                    String note = noteEdt.getText().toString().trim();

                    if (fullName.isEmpty() || phone.isEmpty() || address.isEmpty() || postalCode.isEmpty()) {
                        Toast.makeText(HistoryActivity.this, "Please fill all required fields", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    OrderRepository.updateOrderAddress(order.getId(), fullName, phone, address, postalCode, note, new OrderRepository.OrderOperationCallback() {
                        @Override
                        public void onSuccess() {
                            Toast.makeText(HistoryActivity.this, "Address updated successfully!", Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onError(String message) {
                            Toast.makeText(HistoryActivity.this, "Failed to update address: " + message, Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .create();
        addressDialog.setOnShowListener(d -> {
            android.widget.Button negative = addressDialog.getButton(AlertDialog.BUTTON_NEGATIVE);
            android.widget.Button positive = addressDialog.getButton(AlertDialog.BUTTON_POSITIVE);
            if (negative != null) negative.setTextColor(android.graphics.Color.parseColor("#E53935"));
            if (positive != null) positive.setTextColor(android.graphics.Color.parseColor("#4CAF50"));
        });
        if (addressDialog.getWindow() != null) {
            addressDialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }
        addressDialog.show();
    }

    @Override
    public void onCancelOrder(OrderDomain order) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_cancel_order, null);
        final EditText reasonEdt = dialogView.findViewById(R.id.cancelReasonEdt);
        final android.widget.RadioGroup reasonGroup = dialogView.findViewById(R.id.cancelReasonGroup);
        final android.widget.RadioButton rbOther = dialogView.findViewById(R.id.reason_other);

        reasonGroup.setOnCheckedChangeListener((group, checkedId) -> {
            boolean otherSelected = checkedId == R.id.reason_other;
            reasonEdt.setVisibility(otherSelected ? View.VISIBLE : View.GONE);
        });

        AlertDialog cancelDialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setPositiveButton("Confirm", (d, w) -> {
                    int selectedId = reasonGroup.getCheckedRadioButtonId();
                    if (selectedId == -1) {
                        Toast.makeText(HistoryActivity.this, "Please select a cancellation reason", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String reason;
                    if (selectedId == R.id.reason_other) {
                        reason = reasonEdt.getText().toString().trim();
                        if (reason.isEmpty()) {
                            Toast.makeText(HistoryActivity.this, "Please enter the reason for cancellation", Toast.LENGTH_SHORT).show();
                            return;
                        }
                    } else {
                        android.widget.RadioButton selected = dialogView.findViewById(selectedId);
                        reason = selected.getText().toString();
                    }

                    OrderRepository.cancelOrder(order.getId(), reason, new OrderRepository.OrderOperationCallback() {
                        @Override
                        public void onSuccess() {
                            Toast.makeText(HistoryActivity.this, "Order cancelled successfully!", Toast.LENGTH_SHORT).show();
                        }

                        @Override
                        public void onError(String message) {
                            Toast.makeText(HistoryActivity.this, "Failed to cancel order: " + message, Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .create();
        cancelDialog.setOnShowListener(d -> {
            android.widget.Button negative = cancelDialog.getButton(AlertDialog.BUTTON_NEGATIVE);
            android.widget.Button positive = cancelDialog.getButton(AlertDialog.BUTTON_POSITIVE);
            if (negative != null) negative.setTextColor(android.graphics.Color.parseColor("#E53935"));
            if (positive != null) positive.setTextColor(android.graphics.Color.parseColor("#4CAF50"));
        });
        if (cancelDialog.getWindow() != null) {
            cancelDialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }
        cancelDialog.show();
    }
}
