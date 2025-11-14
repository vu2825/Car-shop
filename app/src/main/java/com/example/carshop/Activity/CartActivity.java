package com.example.carshop.Activity;

import android.os.Bundle;
import android.view.View;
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
import com.example.carshop.Domain.CartItem;
import com.example.carshop.Domain.CarDomain;
import com.example.carshop.Domain.CartManager;
import com.example.carshop.R;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Locale;

public class CartActivity extends BaseActivity {
    private RecyclerView cartView;
    private TextView emptyTxt, totalFeeTxt, deliveryTxt, totalTxt;
    private ImageView backBtn;
    private android.widget.Button checkoutBtn;
    private CartAdapter cartAdapter;
    private ArrayList<CartItem> cartItems;
    private CartManager cartManager;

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

        initView();
        initList();
        setVariable();
        
        // Check if a car was passed from DetailActivity
        handleIntentCar();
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
        cartItems = cartManager.getCartItems();

        cartAdapter = new CartAdapter(cartItems);
        cartAdapter.setOnCartChangeListener(this::calculateCart);

        cartView.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false));
        cartView.setAdapter(cartAdapter);
        
        calculateCart();
    }

    private void setVariable() {
        // Back button functionality
        backBtn.setOnClickListener(v -> finish());

        // Checkout button functionality
        checkoutBtn.setOnClickListener(v -> {
            if (cartItems.isEmpty()) {
                Toast.makeText(this, "Your cart is empty", Toast.LENGTH_SHORT).show();
            } else {
                // Show successful payment message
                Toast.makeText(this, "Payment Successful! Thank you for your purchase.", Toast.LENGTH_LONG).show();
                cartManager.clear();
                cartAdapter.notifyDataSetChanged();
                calculateCart();
            }
        });
    }

    private void calculateCart() {
        double subtotal = 0;
        for (CartItem item : cartItems) {
            subtotal += item.getTotalPrice();
        }
        
        double delivery = 10.0; // Fixed delivery fee
        double total = subtotal + delivery;

        NumberFormat formatter = NumberFormat.getNumberInstance(Locale.US);
        totalFeeTxt.setText("$" + formatter.format(subtotal));
        deliveryTxt.setText("$" + formatter.format(delivery));
        totalTxt.setText("$" + formatter.format(total));

        // Show/hide empty cart message
        if (cartItems.isEmpty()) {
            emptyTxt.setVisibility(View.VISIBLE);
            cartView.setVisibility(View.GONE);
        } else {
            emptyTxt.setVisibility(View.GONE);
            cartView.setVisibility(View.VISIBLE);
        }
    }

    public void refreshCart() {
        cartAdapter.notifyDataSetChanged();
        calculateCart();
    }
}