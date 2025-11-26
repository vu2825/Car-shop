package com.example.carshop.Activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.example.carshop.Adapter.CarReviewsAdapter;
import com.example.carshop.Domain.CarDomain;
import com.example.carshop.Domain.CartDomain;
import com.example.carshop.Domain.CartDomain;
import com.example.carshop.Domain.OrderDomain;
import com.example.carshop.Manager.FavoritesManager;
import com.example.carshop.Manager.CartManager;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityDetailBinding;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Locale;

public class DetailActivity extends BaseActivity {
    private ImageView backBtn;
    ActivityDetailBinding binding;
    CarDomain object;
    private FavoritesManager favoritesManager;
    private CarReviewsAdapter reviewsAdapter;
    private DatabaseReference ordersRef;
    private ValueEventListener reviewsListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        getIntentExtra();
        setVariable();
        setupBottomNavigation();
        setupReviewsSection();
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
        binding.stockTxt.setText(String.valueOf(object.getStockQuantity()));
        binding.purchasesTxt.setText(String.valueOf(object.getTotalSold()));
        // Initial rating shows the stored value; it will be updated once reviews are loaded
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

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (ordersRef != null && reviewsListener != null) {
            ordersRef.removeEventListener(reviewsListener);
        }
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

    private void setupReviewsSection() {
        reviewsAdapter = new CarReviewsAdapter();
        binding.reviewsRecycler.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(this));
        binding.reviewsRecycler.setAdapter(reviewsAdapter);

        if (object != null) {
            loadReviewsForCar();
        } else {
            binding.reviewsSection.setVisibility(View.GONE);
        }
    }

    private void loadReviewsForCar() {
        ordersRef = database.getReference("orders");
        binding.noReviewsText.setVisibility(View.VISIBLE);
        binding.reviewsRecycler.setVisibility(View.GONE);

        reviewsListener = new ValueEventListener() {
            @Override
            public void onDataChange(@androidx.annotation.NonNull DataSnapshot snapshot) {
                if (object == null) {
                    return;
                }

                String currentCarId = object.getId();
                String currentCarTitle = object.getTitle();

                ArrayList<OrderDomain> carReviews = new ArrayList<>();
                double sum = 0;
                int count = 0;

                for (DataSnapshot child : snapshot.getChildren()) {
                    OrderDomain order = child.getValue(OrderDomain.class);
                    if (order == null || !order.hasReview() || order.getItems() == null) continue;

                    boolean containsCar = false;
                    for (CartDomain item : order.getItems()) {
                        if (item == null || item.getCar() == null || item.getCar().getId() == null) continue;
                        String itemCarId = item.getCar().getId();
                        String itemTitle = item.getCar().getTitle();

                        if (currentCarId != null && currentCarId.equals(itemCarId)) {
                            containsCar = true;
                            break;
                        }

                        if (!containsCar && currentCarTitle != null && itemTitle != null
                                && currentCarTitle.equals(itemTitle)) {
                            containsCar = true;
                            break;
                        }
                    }

                    if (containsCar) {
                        carReviews.add(order);
                        if (order.getReviewRating() != null) {
                            sum += order.getReviewRating();
                            count++;
                        }
                    }
                }

                reviewsAdapter.setItems(carReviews);

                if (carReviews.isEmpty()) {
                    binding.noReviewsText.setVisibility(View.VISIBLE);
                    binding.reviewsRecycler.setVisibility(View.GONE);
                    binding.averageRatingBar.setRating(0);
                    binding.averageRatingText.setText("0.0");
                    binding.reviewsCountText.setText("(0 reviews)");
                    binding.ratingTxt.setText("0.0");
                } else {
                    binding.noReviewsText.setVisibility(View.GONE);
                    binding.reviewsRecycler.setVisibility(View.VISIBLE);

                    double average = count > 0 ? sum / count : 0;
                    float avgFloat = (float) average;
                    binding.averageRatingBar.setRating(avgFloat);
                    binding.averageRatingText.setText(String.format(Locale.US, "%.1f", average));
                    binding.reviewsCountText.setText(String.format(Locale.US, "(%d reviews)", count));

                    // Keep the main rating text in sync with the calculated average
                    binding.ratingTxt.setText(String.format(Locale.US, "%.1f", average));

                    // Optionally update the car rating in the database so it can be reused elsewhere
                    if (object != null && object.getId() != null) {
                        database.getReference("Cars")
                                .child(object.getId())
                                .child("rating")
                                .setValue(average);
                    }
                }
            }

            @Override
            public void onCancelled(@androidx.annotation.NonNull DatabaseError error) {
                binding.noReviewsText.setVisibility(View.VISIBLE);
                binding.noReviewsText.setText("Failed to load reviews.");
                binding.reviewsRecycler.setVisibility(View.GONE);
            }
        };

        ordersRef.addValueEventListener(reviewsListener);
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
