package com.example.carshop.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.example.carshop.Domain.CarDomain;
import com.example.carshop.Domain.CartDomain;
import com.example.carshop.Manager.FavoritesManager;
import com.example.carshop.Manager.CartManager;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityDetailBinding;

import java.text.NumberFormat;
import java.util.Locale;

public class DetailActivity extends BaseActivity {
    private ImageView backBtn;
    ActivityDetailBinding binding;
    CarDomain object;
    private FavoritesManager favoritesManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        getIntentExtra();
        setVariable();
        setupBottomNavigation();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateBottomNavigationBadges();
    }

    private void setVariable() {
        favoritesManager = FavoritesManager.getInstance();

        backBtn = binding.backBtn;
        backBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            backBtn.startAnimation(flash);
            finish();
        });

        if (object == null) {
            Toast.makeText(this, "Error loading car details", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        binding.titleTxt.setText(object.getTitle());
        binding.descriptionTxt.setText(object.getDescription());
        binding.totalCapacityTxt.setText(object.getTotalCapacity());
        binding.highestSpeedTxt.setText(object.getHighestSpeed());
        binding.engineOutputTxt.setText(object.getEngineOutput());
        binding.priceTxt.setText("$" + NumberFormat.getNumberInstance(Locale.US).format(object.getPrice()));
        binding.ratingTxt.setText(String.valueOf(object.getRating()));

        Glide.with(DetailActivity.this)
                .load(object.getPicUrl())
                .into(binding.pic);

        // Buy Now button click listener
        binding.addToCartBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            Intent intent = new Intent(DetailActivity.this, CartActivity.class);
            intent.putExtra("carToAdd", object);
            startActivity(intent);
        });

        // Favorite icon click listener
        updateFavoriteIcon();
        binding.imageView7.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            toggleFavorite();
        });
    }

    private void toggleFavorite() {
        if (object == null) return;
        if (favoritesManager.isFavorite(object)) {
            favoritesManager.removeFromFavorites(object);
        } else {
            favoritesManager.addToFavorites(object);
        }
        updateFavoriteIcon();
        updateBottomNavigationBadges();
    }

    private void updateFavoriteIcon() {
        if (object == null) return;
        if (favoritesManager != null && favoritesManager.isFavorite(object)) {
            binding.imageView7.setImageResource(R.drawable.read_heart);
        } else {
            binding.imageView7.setImageResource(R.drawable.white_heart);
        }
    }

    private void setupBottomNavigation() {
        findViewById(R.id.homeBtn).setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            Intent intent = new Intent(DetailActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });

        findViewById(R.id.favoritesBtn).setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            Intent intent = new Intent(DetailActivity.this, FavoritesActivity.class);
            startActivity(intent);
        });

        findViewById(R.id.cartBtn).setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            Intent intent = new Intent(DetailActivity.this, CartActivity.class);
            startActivity(intent);
        });

        findViewById(R.id.historyBtn).setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            Intent intent = new Intent(DetailActivity.this, HistoryActivity.class);
            startActivity(intent);
        });

        findViewById(R.id.profileBtn).setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            
            Intent intent = new Intent(DetailActivity.this, ProfileActivity.class);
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

    private void getIntentExtra() {
        object = (CarDomain) getIntent().getSerializableExtra("object");

    }
}
