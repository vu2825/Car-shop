package com.example.carshop.Activity;

import android.os.Bundle;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.carshop.Adapter.CartAdapter;
import android.content.Intent;

import com.example.carshop.Data.OrderRepository;
import com.example.carshop.Data.UserDataRepository;
import com.example.carshop.Domain.CartDomain;
import com.example.carshop.Domain.CarDomain;
import com.example.carshop.Domain.OrderDomain;
import com.example.carshop.Domain.OrderStatus;
import com.example.carshop.Manager.CartManager;
import com.example.carshop.Manager.FavoritesManager;
import com.example.carshop.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Locale;

public class CartActivity extends BaseActivity implements CartManager.OnCartChangedListener {
    private RecyclerView cartView;
    private TextView emptyTxt, totalFeeTxt, deliveryTxt, totalTxt;
    private ImageView backBtn;
    private android.widget.Button checkoutBtn;
    private CartAdapter cartAdapter;
    private ArrayList<CartDomain> cartDomains;
    private CartManager cartManager;
    private FirebaseAuth auth;
    private static final double DELIVERY_FEE = 10.0;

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

            FirebaseUser user = auth.getCurrentUser();
            if (user == null) {
                redirectToLogin();
                return;
            }

            double subtotal = computeSubtotal();
            double delivery = DELIVERY_FEE;
            double total = subtotal + delivery;

            ArrayList<CartDomain> snapshot = new ArrayList<>();
            for (CartDomain item : cartDomains) {
                snapshot.add(new CartDomain(item.getCar(), item.getQuantity()));
            }

            checkoutBtn.setEnabled(false);
            checkoutBtn.setText("Placing order...");

            OrderDomain order = new OrderDomain();
            order.setUserId(user.getUid());
            order.setUserEmail(user.getEmail());
            order.setCreatedAt(System.currentTimeMillis());
            order.setItems(snapshot);
            order.setSubtotal(subtotal);
            order.setDeliveryFee(delivery);
            order.setTotal(total);
            order.setStatus(OrderStatus.PLACED);

            OrderRepository.createOrder(order, new OrderRepository.OrderOperationCallback() {
                @Override
                public void onSuccess() {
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

    private void redirectToLogin() {
        Intent intent = new Intent(CartActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}