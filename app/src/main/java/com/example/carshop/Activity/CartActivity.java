package com.example.carshop.Activity;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.carshop.Adapter.CartAdapter;
import com.example.carshop.Data.NotificationRepository;
import com.example.carshop.Data.OrderRepository;
import com.example.carshop.Data.UserDataRepository;
import com.example.carshop.Domain.CarDomain;
import com.example.carshop.Domain.CartDomain;
import com.example.carshop.Domain.OrderDomain;
import com.example.carshop.Domain.OrderStatus;
import com.example.carshop.Domain.UserProfile;
import com.example.carshop.Manager.CartManager;
import com.example.carshop.Manager.FavoritesManager;
import com.example.carshop.R;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Locale;

public class CartActivity extends BaseActivity implements CartManager.OnCartChangedListener {
    private RecyclerView cartView;
    private TextView emptyTxt, totalFeeTxt, deliveryTxt, totalTxt, clearAllTxt;
    private ImageView backBtn;
    private android.widget.Button checkoutBtn;
    private CartAdapter cartAdapter;
    private ArrayList<CartDomain> cartDomains;
    private CartManager cartManager;
    private FirebaseAuth auth;
    private static final double DELIVERY_FEE = 10.0;
    private UserProfile currentUserProfile;
    private DatabaseReference userRef;
    private ValueEventListener profileListener;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_cart);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        auth = FirebaseAuth.getInstance();
        initView();
        initList();
        setVariable();
        setupBottomNavigation();

        // Check if a car was passed from DetailActivity
        handleIntentCar();
        loadUserProfile();
    }

    @Override
    protected void onStart() {
        super.onStart();
        cartManager.addListener(this);
    }

    @Override
    protected void onStop() {
        super.onStop();
        cartManager.removeListener(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateBottomNavigationBadges();
    }

    private void handleIntentCar() {
        CarDomain carToAdd = (CarDomain) getIntent().getSerializableExtra("carToAdd");
        if (carToAdd != null) {
            cartManager.addToCart(carToAdd);
            cartAdapter.notifyDataSetChanged();
            calculateCart();
        }
    }

    private void initView() {
        cartView = findViewById(R.id.cartView);
        emptyTxt = findViewById(R.id.emptyTxt);
        totalFeeTxt = findViewById(R.id.totalFeeTxt);
        deliveryTxt = findViewById(R.id.deliveryTxt);
        totalTxt = findViewById(R.id.totalTxt);
        backBtn = findViewById(R.id.imageView6);
        checkoutBtn = findViewById(R.id.checkoutBtn);
        clearAllTxt = findViewById(R.id.clearAllTxt);
    }

    private void initList() {
        cartManager = CartManager.getInstance();
        cartDomains = cartManager.getCartItems();

        cartAdapter = new CartAdapter(cartDomains);
        cartAdapter.setOnCartChangeListener(this::calculateCart);

        cartView.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false));
        cartView.setAdapter(cartAdapter);

        calculateCart();
    }

    private void setVariable() {
        // Back button functionality
        backBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            backBtn.startAnimation(flash);
            finish();
        });

        // Checkout button functionality
        checkoutBtn.setOnClickListener(v -> {
            if (cartDomains.isEmpty()) {
                Toast.makeText(this, "Your cart is empty", Toast.LENGTH_SHORT).show();
                return;
            }

            showDeliveryInfoDialog();
        });

        if (clearAllTxt != null) {
            clearAllTxt.setOnClickListener(v -> {
                Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
                clearAllTxt.startAnimation(flash);
                cartManager.clear();
                cartAdapter.notifyDataSetChanged();
                calculateCart();
                Toast.makeText(this, "All items cleared from cart", Toast.LENGTH_SHORT).show();
            });
        }
    }

    private void showDeliveryInfoDialog() {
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

        addAddressChip.setOnClickListener(v -> {
            fullNameEdt.setText("");
            phoneEdt.setText("");
            addressEdt.setText("");
            postalCodeEdt.setText("");
            noteEdt.setText("");
            if (saveAddressChk != null) saveAddressChk.setChecked(true);
            Toast.makeText(CartActivity.this, "Enter address details below, then Confirm to save", Toast.LENGTH_SHORT).show();
            if (selectedNamePhoneTxt != null) selectedNamePhoneTxt.setText("");
            if (selectedAddressTxt != null) selectedAddressTxt.setText("");
        });

        if (currentUserProfile != null) {
            fullNameEdt.setText(currentUserProfile.getFullName());
            phoneEdt.setText(currentUserProfile.getPhoneNumber());
            addressEdt.setText(currentUserProfile.getLocation());
        }

        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            if (saveAddressChk != null) saveAddressChk.setEnabled(false);
            if (savedGroup != null) {
                Chip chip = new Chip(CartActivity.this);
                chip.setText("Sign in to view saved addresses");
                chip.setEnabled(false);
                savedGroup.addView(chip);
            }
            if (deleteSelectedBtn != null) deleteSelectedBtn.setEnabled(false);
        } else {
            DatabaseReference addrRef = FirebaseDatabase.getInstance().getReference("userData")
                    .child(user.getUid()).child("addresses");
            addressesRefHolder[0] = addrRef;
            addrRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    savedGroup.removeAllViews();
                    ArrayList<DataSnapshot> list = new ArrayList<>();
                    for (DataSnapshot child : snapshot.getChildren()) {
                        list.add(child);
                    }
                    for (DataSnapshot child : list) {
                        String f = child.child("fullName").getValue(String.class);
                        String p = child.child("phone").getValue(String.class);
                        String a = child.child("address").getValue(String.class);
                        String pc = child.child("postalCode").getValue(String.class);
                        String n = child.child("note").getValue(String.class);
                        String key = child.getKey();
                        String text = (f == null ? "" : f) + " • " + (a == null ? "" : a);
                        Chip chip = new Chip(CartActivity.this);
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
                        Chip chip = new Chip(CartActivity.this);
                        chip.setText("No saved addresses");
                        chip.setEnabled(false);
                        savedGroup.addView(chip);
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                }
            });
            if (deleteSelectedBtn != null) {
                deleteSelectedBtn.setOnClickListener(v -> {
                    String k = selectedKey[0];
                    DatabaseReference ref = addressesRefHolder[0];
                    if (k == null || ref == null) {
                        Toast.makeText(CartActivity.this, "Select an address to delete", Toast.LENGTH_SHORT).show();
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
                    fullNameEdt.setText("");
                    phoneEdt.setText("");
                    addressEdt.setText("");
                    postalCodeEdt.setText("");
                    noteEdt.setText("");
                    deleteSelectedBtn.setEnabled(false);
                    Toast.makeText(CartActivity.this, "Address deleted", Toast.LENGTH_SHORT).show();
                });
            }
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setPositiveButton("Confirm", (d, w) -> {
                    String fullName = fullNameEdt.getText().toString().trim();
                    String phone = phoneEdt.getText().toString().trim();
                    String address = addressEdt.getText().toString().trim();
                    String postalCode = postalCodeEdt.getText().toString().trim();
                    String note = noteEdt.getText().toString().trim();

                    if (fullName.isEmpty() || phone.isEmpty() || address.isEmpty() || postalCode.isEmpty()) {
                        Toast.makeText(CartActivity.this, "Please fill all required fields", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (saveAddressChk != null && saveAddressChk.isChecked()) {
                        FirebaseUser u = auth.getCurrentUser();
                        if (u != null) {
                            DatabaseReference addrRef = addressesRefHolder[0] != null
                                    ? addressesRefHolder[0]
                                    : FirebaseDatabase.getInstance().getReference("userData").child(u.getUid()).child("addresses");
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
                    placeOrder(fullName, phone, address, postalCode, note);
                })
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setBackgroundColor(Color.parseColor("#000000"));
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setTextColor(Color.WHITE);

            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                    .setTextColor(Color.parseColor("#666666"));
        });

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.setCanceledOnTouchOutside(false);
        dialog.show();
    }

    private void placeOrder(String fullName, String phone, String address, String postalCode, String note) {
        double subtotal = computeSubtotal();
        double delivery = DELIVERY_FEE;
        double total = subtotal + delivery;

        ArrayList<CartDomain> snapshot = new ArrayList<>();
        for (CartDomain item : cartDomains) {
            CarDomain car = item.getCar();
            if (car != null) {
                // Ensure the full car object is used for the snapshot
                snapshot.add(new CartDomain(car, item.getQuantity()));
            }
        }

        checkoutBtn.setEnabled(false);
        checkoutBtn.setText("Placing order...");

        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            Toast.makeText(CartActivity.this, "Please log in to place an order", Toast.LENGTH_SHORT).show();
            redirectToLogin();
            return;
        }

        OrderDomain order = new OrderDomain();
        order.setUserId(user.getUid());
        order.setUserEmail(user.getEmail());
        order.setFullName(fullName);
        order.setPhone(phone);
        order.setAddress(address);
        order.setPostalCode(postalCode);
        order.setNote(note);
        order.setCreatedAt(System.currentTimeMillis());
        order.setItems(snapshot);
        order.setSubtotal(subtotal);
        order.setDeliveryFee(delivery);
        order.setTotal(total);
        order.setStatus(OrderStatus.PLACED);

        OrderRepository.createOrder(order, new OrderRepository.OrderOperationCallback() {
            @Override
            public void onSuccess() {
                NotificationRepository.addNotification("New order from " + user.getEmail(), "new_order");
                Toast.makeText(CartActivity.this, "Order placed successfully!", Toast.LENGTH_SHORT).show();
                cartManager.clear();
                cartAdapter.notifyDataSetChanged();
                calculateCart();
                checkoutBtn.setEnabled(true);
                checkoutBtn.setText("Checkout");
                startActivity(new Intent(CartActivity.this, HistoryActivity.class));
            }

            @Override
            public void onError(String message) {
                checkoutBtn.setEnabled(true);
                checkoutBtn.setText("Checkout");
                Toast.makeText(CartActivity.this, "Failed to place order: " + message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void calculateCart() {
        double subtotal = computeSubtotal();
        double delivery = DELIVERY_FEE;
        double total = subtotal + delivery;

        NumberFormat formatter = NumberFormat.getNumberInstance(Locale.US);
        totalFeeTxt.setText("$" + formatter.format(subtotal));
        deliveryTxt.setText("$" + formatter.format(delivery));
        totalTxt.setText("$" + formatter.format(total));

        // Show/hide empty cart message
        if (cartDomains.isEmpty()) {
            emptyTxt.setVisibility(View.VISIBLE);
            cartView.setVisibility(View.GONE);
        } else {
            emptyTxt.setVisibility(View.GONE);
            cartView.setVisibility(View.VISIBLE);
        }

        // Update bottom navigation badge immediately
        updateBottomNavigationBadges();
        UserDataRepository.saveCart(cartDomains);
    }

    private double computeSubtotal() {
        double subtotal = 0;
        for (CartDomain item : cartDomains) {
            subtotal += item.getTotalPrice();
        }
        return subtotal;
    }

    public void refreshCart() {
        cartAdapter.notifyDataSetChanged();
        calculateCart();
    }

    @Override
    public void onCartChanged() {
        runOnUiThread(this::refreshCart);
    }

    private void setupBottomNavigation() {
        findViewById(R.id.homeBtn).setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            checkoutBtn.startAnimation(flash);

            Intent intent = new Intent(CartActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });

        findViewById(R.id.favoritesBtn).setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            checkoutBtn.startAnimation(flash);

            Intent intent = new Intent(CartActivity.this, FavoritesActivity.class);
            startActivity(intent);
        });

        findViewById(R.id.cartBtn).setOnClickListener(v -> {
            // Already on cart page
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            checkoutBtn.startAnimation(flash);
        });

        findViewById(R.id.historyBtn).setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            checkoutBtn.startAnimation(flash);
            startActivity(new Intent(CartActivity.this, HistoryActivity.class));
        });

        findViewById(R.id.profileBtn).setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            checkoutBtn.startAnimation(flash);

            Intent intent = new Intent(CartActivity.this, ProfileActivity.class);
            startActivity(intent);
        });

        updateBottomNavigationBadges();
    }

    private void updateBottomNavigationBadges() {
        FavoritesManager favoritesManager = FavoritesManager.getInstance();
        CartManager cartManager = CartManager.getInstance();

        TextView favoritesBadge = findViewById(R.id.favoritesBadge);
        TextView cartBadge = findViewById(R.id.cartBadge);

        int favoritesCount = favoritesManager.getCount();
        if (favoritesCount > 0) {
            favoritesBadge.setVisibility(View.VISIBLE);
            favoritesBadge.setText(String.valueOf(favoritesCount));
        } else {
            favoritesBadge.setVisibility(View.GONE);
        }

        int cartCount = 0;
        for (CartDomain item : cartManager.getCartItems()) {
            cartCount += item.getQuantity();
        }
        if (cartCount > 0) {
            cartBadge.setVisibility(View.VISIBLE);
            cartBadge.setText(String.valueOf(cartCount));
        } else {
            cartBadge.setVisibility(View.GONE);
        }
    }

    private void loadUserProfile() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            return;
        }

        userRef = database.getReference("users").child(user.getUid());
        profileListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                currentUserProfile = snapshot.getValue(UserProfile.class);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(CartActivity.this, "Failed to load user profile.", Toast.LENGTH_SHORT).show();
            }
        };
        userRef.addListenerForSingleValueEvent(profileListener);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (userRef != null && profileListener != null) {
            userRef.removeEventListener(profileListener);
        }
    }

    private void redirectToLogin() {
        Intent intent = new Intent(CartActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
