package com.example.carshop.Activity;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.EditText;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;


import com.example.carshop.Adapter.OrdersAdapter;
import com.example.carshop.Data.OrderRepository;
import com.example.carshop.Domain.CartDomain;
import com.example.carshop.Domain.CarDomain;
import com.example.carshop.Domain.OrderDomain;
import com.example.carshop.Domain.OrderStatus;
import com.example.carshop.Manager.CartManager;
import com.example.carshop.Manager.FavoritesManager;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityHistoryBinding;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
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
                    OrderDomain order = parseOrder(child);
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

    private OrderDomain parseOrder(DataSnapshot snap) {
        if (snap == null) return null;
        OrderDomain o = new OrderDomain();
        o.setId(snap.getKey());
        o.setUserId(getString(snap, "userId"));
        o.setUserEmail(getString(snap, "userEmail"));
        o.setFullName(getString(snap, "fullName"));
        o.setPhone(getString(snap, "phone"));
        o.setAddress(getString(snap, "address"));
        o.setPostalCode(getString(snap, "postalCode"));
        o.setNote(getString(snap, "note"));
        o.setCreatedAt(getLong(snap, "createdAt"));
        o.setSubtotal(getDouble(snap, "subtotal"));
        o.setDeliveryFee(getDouble(snap, "deliveryFee"));
        o.setTotal(getDouble(snap, "total"));
        o.setStatus(getString(snap, "status"));
        ArrayList<CartDomain> items = new ArrayList<>();
        DataSnapshot itemsSnap = snap.child("items");
        for (DataSnapshot item : itemsSnap.getChildren()) {
            CartDomain cart = parseCart(item);
            if (cart != null) items.add(cart);
        }
        o.setItems(items);
        Object rr = snap.child("reviewRating").getValue();
        if (rr instanceof Number) {
            o.setReviewRating(((Number) rr).floatValue());
        } else if (rr instanceof String) {
            try { o.setReviewRating(Float.parseFloat(((String) rr).trim())); } catch (Exception ignored) {}
        }
        o.setReviewComment(getString(snap, "reviewComment"));
        o.setCancellationReason(getString(snap, "cancellationReason"));
        return o;
    }

    private CartDomain parseCart(DataSnapshot snap) {
        if (snap == null) return null;
        CartDomain cart = new CartDomain();
        cart.setQuantity((int) getDouble(snap, "quantity"));
        CarDomain car = parseCar(snap.child("car"));
        cart.setCar(car);
        return cart;
    }

    private CarDomain parseCar(DataSnapshot snap) {
        if (snap == null) return null;
        CarDomain car = new CarDomain();
        String embeddedId = getString(snap, "id");
        car.setId(embeddedId != null ? embeddedId : snap.getKey());
        car.setTitle(getString(snap, "title"));
        car.setDescription(getString(snap, "description"));
        car.setPicUrl(getString(snap, "picUrl"));
        car.setTotalCapacity((int) getDouble(snap, "totalCapacity"));
        car.setEngineOutput((int) getDouble(snap, "engineOutput"));
        car.setHighestSpeed((int) getDouble(snap, "highestSpeed"));
        car.setPrice(getDouble(snap, "price"));
        car.setRating(getDouble(snap, "rating"));
        car.setStockQuantity((int) getDouble(snap, "stockQuantity"));
        car.setTotalSold((int) getDouble(snap, "totalSold"));
        car.setCreatedAt(getLong(snap, "createdAt"));
        car.setYear((int) getDouble(snap, "year"));
        car.setMileage((int) getDouble(snap, "mileage"));
        return car;
    }

    private String getString(DataSnapshot snap, String key) {
        Object v = snap.child(key).getValue();
        return v == null ? null : v.toString();
    }

    private double getDouble(DataSnapshot snap, String key) {
        Object v = snap.child(key).getValue();
        if (v instanceof Number) {
            return ((Number) v).doubleValue();
        }
        if (v instanceof String) {
            String s = ((String) v).trim();
            s = s.replace(",", "");
            s = s.replaceAll("[^0-9.-]", "");
            int firstDot = s.indexOf('.');
            int lastDot = s.lastIndexOf('.');
            if (firstDot != lastDot) {
                s = s.replace(".", "");
            }
            try {
                return Double.parseDouble(s);
            } catch (Exception ignored) {}
        }
        return 0;
    }

    private long getLong(DataSnapshot snap, String key) {
        Object v = snap.child(key).getValue();
        if (v instanceof Number) {
            return ((Number) v).longValue();
        }
        if (v instanceof String) {
            try { return Long.parseLong(((String) v).trim()); } catch (Exception ignored) {}
        }
        return 0;
    }

    private void setupBottomNavigation() {
        BottomNavigationView bottomNavigationView = findViewById(R.id.bottomNavigationView);
        View bottomNavContainer = findViewById(R.id.bottomNavigationViewContainer);
        if (bottomNavigationView != null) {
            final ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) bottomNavigationView.getLayoutParams();
            ViewCompat.setOnApplyWindowInsetsListener(bottomNavigationView, (v, insets) -> {
                int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
                params.bottomMargin = bottomInset;
                v.setLayoutParams(params);
                return insets;
            });
        }

        if (bottomNavContainer != null) {
            ViewCompat.requestApplyInsets(bottomNavContainer);
        }

        findViewById(R.id.homeBtn).setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            Intent intent = new Intent(HistoryActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });

        findViewById(R.id.favoritesBtn).setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            startActivity(new Intent(HistoryActivity.this, FavoritesActivity.class));
        });
        findViewById(R.id.cartBtn).setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            startActivity(new Intent(HistoryActivity.this, CartActivity.class));
        });
        findViewById(R.id.historyBtn).setOnClickListener(v -> {
            // already here
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
        });
        findViewById(R.id.profileBtn).setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            startActivity(new Intent(HistoryActivity.this, ProfileActivity.class));
        });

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
        final android.widget.CheckBox saveAddressChk = dialogView.findViewById(R.id.saveAddressChk);
        final ChipGroup savedGroup = dialogView.findViewById(R.id.savedAddressesGroup);
        final Chip addAddressChip = dialogView.findViewById(R.id.addAddressChip);
        final TextView selectedNamePhoneTxt = dialogView.findViewById(R.id.selectedNamePhoneTxt);
        final TextView selectedAddressTxt = dialogView.findViewById(R.id.selectedAddressTxt);
        final android.widget.Button deleteSelectedBtn = dialogView.findViewById(R.id.deleteSelectedBtn);
        final String[] selectedKey = new String[1];
        final DatabaseReference[] addressesRefHolder = new DatabaseReference[1];

        fullNameEdt.setText(order.getFullName());
        phoneEdt.setText(order.getPhone());
        addressEdt.setText(order.getAddress());
        postalCodeEdt.setText(order.getPostalCode());
        noteEdt.setText(order.getNote());

        if (addAddressChip != null) {
            addAddressChip.setOnClickListener(v -> {
                fullNameEdt.setText("");
                phoneEdt.setText("");
                addressEdt.setText("");
                postalCodeEdt.setText("");
                noteEdt.setText("");
                if (saveAddressChk != null) saveAddressChk.setChecked(true);
                if (selectedNamePhoneTxt != null) selectedNamePhoneTxt.setText("");
                if (selectedAddressTxt != null) selectedAddressTxt.setText("");
                selectedKey[0] = null;
                if (deleteSelectedBtn != null) deleteSelectedBtn.setEnabled(false);
            });
        }

        FirebaseUser u = auth.getCurrentUser();
        if (u != null && savedGroup != null) {
            DatabaseReference addrRef = database.getReference("userData").child(u.getUid()).child("addresses");
            addressesRefHolder[0] = addrRef;
            ValueEventListener addrListener = new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    savedGroup.removeAllViews();
                    java.util.ArrayList<DataSnapshot> list = new java.util.ArrayList<>();
                    for (DataSnapshot child : snapshot.getChildren()) list.add(child);
                    for (DataSnapshot child : list) {
                        String f = child.child("fullName").getValue(String.class);
                        String p = child.child("phone").getValue(String.class);
                        String a = child.child("address").getValue(String.class);
                        String pc = child.child("postalCode").getValue(String.class);
                        String n = child.child("note").getValue(String.class);
                        String key = child.getKey();
                        String text = (f == null ? "" : f) + " • " + (a == null ? "" : a);
                        Chip chip = new Chip(HistoryActivity.this);
                        chip.setText(text);
                        chip.setChipBackgroundColor(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#EDE7F6")));
                        chip.setTextColor(android.graphics.Color.parseColor("#1B1F2C"));
                        chip.setTag(key);
                        chip.setOnClickListener(v -> {
                            if (f != null) fullNameEdt.setText(f);
                            if (p != null) phoneEdt.setText(p);
                            if (a != null) addressEdt.setText(a);
                            if (pc != null) postalCodeEdt.setText(pc);
                            if (n != null) noteEdt.setText(n);
                            if (selectedNamePhoneTxt != null) {
                                selectedNamePhoneTxt.setText((f == null ? "" : f) + " | " + (p == null ? "" : p));
                            }
                            if (selectedAddressTxt != null) {
                                selectedAddressTxt.setText(a == null ? "" : a);
                            }
                            selectedKey[0] = key;
                            if (deleteSelectedBtn != null) deleteSelectedBtn.setEnabled(true);
                        });
                        savedGroup.addView(chip);
                    }
                    if (savedGroup.getChildCount() == 0) {
                        Chip chip = new Chip(HistoryActivity.this);
                        chip.setText("No saved addresses");
                        chip.setEnabled(false);
                        savedGroup.addView(chip);
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            };
            addrRef.addValueEventListener(addrListener);
            dialogListeners.add(new ListenerBinding(addrRef, addrListener));

            if (deleteSelectedBtn != null) {
                deleteSelectedBtn.setOnClickListener(v -> {
                    String k = selectedKey[0];
                    DatabaseReference ref = addressesRefHolder[0];
                    if (k == null || ref == null) {
                        Toast.makeText(HistoryActivity.this, "Select an address to delete", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    ref.child(k).removeValue();
                    for (int i = 0; i < savedGroup.getChildCount(); i++) {
                        View childView = savedGroup.getChildAt(i);
                        Object tag = childView.getTag();
                        if (tag != null && tag.equals(k)) {
                            savedGroup.removeView(childView);
                            break;
                        }
                    }
                    selectedKey[0] = null;
                    if (selectedNamePhoneTxt != null) selectedNamePhoneTxt.setText("");
                    if (selectedAddressTxt != null) selectedAddressTxt.setText("");
                    deleteSelectedBtn.setEnabled(false);
                    Toast.makeText(HistoryActivity.this, "Address deleted", Toast.LENGTH_SHORT).show();
                });
            }
        } else {
            if (savedGroup != null) {
                Chip chip = new Chip(HistoryActivity.this);
                chip.setText("Sign in to view saved addresses");
                chip.setEnabled(false);
                savedGroup.addView(chip);
            }
            if (deleteSelectedBtn != null) deleteSelectedBtn.setEnabled(false);
        }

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

                    if (saveAddressChk != null && saveAddressChk.isChecked()) {
                        FirebaseUser cu = auth.getCurrentUser();
                        if (cu != null) {
                            DatabaseReference addrRef = addressesRefHolder[0] != null
                                    ? addressesRefHolder[0]
                                    : database.getReference("userData").child(cu.getUid()).child("addresses");
                            java.util.HashMap<String, Object> entry = new java.util.HashMap<>();
                            entry.put("fullName", fullName);
                            entry.put("phone", phone);
                            entry.put("address", address);
                            entry.put("postalCode", postalCode);
                            entry.put("note", note);
                            String key = selectedKey[0];
                            if (key != null && !key.isEmpty()) {
                                addrRef.child(key).setValue(entry);
                            } else {
                                addrRef.push().setValue(entry);
                            }
                        }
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
        addressDialog.setCanceledOnTouchOutside(false);
        addressDialog.setOnDismissListener(d -> {
            for (ListenerBinding lb : dialogListeners) {
                if (lb.ref != null && lb.listener != null) lb.ref.removeEventListener(lb.listener);
            }
            dialogListeners.clear();
        });
        addressDialog.show();
    }

    private final java.util.List<ListenerBinding> dialogListeners = new java.util.ArrayList<>();
    private static class ListenerBinding {
        final DatabaseReference ref;
        final ValueEventListener listener;
        ListenerBinding(DatabaseReference r, ValueEventListener l) { this.ref = r; this.listener = l; }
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
