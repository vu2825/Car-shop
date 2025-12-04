package com.example.carshop.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.carshop.Adapter.FavoritesAdapter;
import com.example.carshop.Domain.CarDomain;
import com.example.carshop.Manager.FavoritesManager;
import com.example.carshop.Manager.CartManager;
import com.example.carshop.Domain.CartDomain;
import com.example.carshop.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;

public class FavoritesActivity extends BaseActivity implements FavoritesManager.OnFavoritesChangedListener {
    private RecyclerView favoritesView;
    private TextView emptyTxt;
    private TextView clearAllTxt;
    private ImageView backBtn;
    private FavoritesAdapter favoritesAdapter;
    private ArrayList<CarDomain> favorites;
    private FavoritesManager favoritesManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_favorites);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initView();
        initList();
        setVariable();
        setupBottomNavigation();
    }

    private void initView() {
        favoritesView = findViewById(R.id.favoritesView);
        emptyTxt = findViewById(R.id.emptyTxt);
        backBtn = findViewById(R.id.imageView6);
        clearAllTxt = findViewById(R.id.clearAllTxt);
    }

    private void initList() {
        favoritesManager = FavoritesManager.getInstance();
        // Create a new ArrayList to hold a copy of favorites
        favorites = new ArrayList<>(favoritesManager.getFavorites());

        favoritesAdapter = new FavoritesAdapter(favorites);
        favoritesAdapter.setOnFavoriteRemovedListener(this::refreshFavorites);
        favoritesView.setLayoutManager(new GridLayoutManager(this, 2));
        favoritesView.setAdapter(favoritesAdapter);
        
        updateEmptyState();
    }

    private void setVariable() {
        backBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            backBtn.startAnimation(flash);
            finish();
        });

        clearAllTxt.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            clearAllTxt.startAnimation(flash);
            favoritesManager.clear();
            refreshFavorites();
        });
    }

    private void updateEmptyState() {
        if (favorites.isEmpty()) {
            emptyTxt.setVisibility(View.VISIBLE);
            favoritesView.setVisibility(View.GONE);
        } else {
            emptyTxt.setVisibility(View.GONE);
            favoritesView.setVisibility(View.VISIBLE);
        }
    }

    public void refreshFavorites() {
        favorites.clear();
        favorites.addAll(favoritesManager.getFavorites());
        favoritesAdapter.notifyDataSetChanged();
        updateEmptyState();
        updateBottomNavigationBadges();
    }

    @Override
    protected void onStart() {
        super.onStart();
        favoritesManager.addListener(this);
        refreshFavorites();
    }

    @Override
    protected void onStop() {
        super.onStop();
        favoritesManager.removeListener(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateBottomNavigationBadges();
    }

    @Override
    public void onFavoritesChanged() {
        runOnUiThread(this::refreshFavorites);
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

        findViewById(R.id.homeBtn).setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            Intent intent = new Intent(FavoritesActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
        
        findViewById(R.id.favoritesBtn).setOnClickListener(v -> {
            // Already on favorites page
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
        });
        
        findViewById(R.id.cartBtn).setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            Intent intent = new Intent(FavoritesActivity.this, CartActivity.class);
            startActivity(intent);
        });

        findViewById(R.id.historyBtn).setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            Intent intent = new Intent(FavoritesActivity.this, HistoryActivity.class);
            startActivity(intent);
        });
        
        findViewById(R.id.profileBtn).setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            Intent intent = new Intent(FavoritesActivity.this, ProfileActivity.class);
            startActivity(intent);
        });
        
        updateBottomNavigationBadges();
    }
    
    private void updateBottomNavigationBadges() {
        CartManager cartManager = CartManager.getInstance();
        
        TextView favoritesBadge = findViewById(R.id.favoritesBadge);
        TextView cartBadge = findViewById(R.id.cartBadge);
        
        int favoritesCount = favoritesManager.getCount();
        if (favoritesCount > 0) {
            favoritesBadge.setVisibility(android.view.View.VISIBLE);
            favoritesBadge.setText(String.valueOf(favoritesCount));
        } else {
            favoritesBadge.setVisibility(android.view.View.GONE);
        }
        
        int cartCount = 0;
        for (CartDomain item : cartManager.getCartItems()) {
            cartCount += item.getQuantity();
        }
        if (cartCount > 0) {
            cartBadge.setVisibility(android.view.View.VISIBLE);
            cartBadge.setText(String.valueOf(cartCount));
        } else {
            cartBadge.setVisibility(android.view.View.GONE);
        }
    }
}
