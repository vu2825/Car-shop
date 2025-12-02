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
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
        binding.priceTxt.setText("VND " + NumberFormat.getNumberInstance(new Locale("vi","VN")).format(object.getPrice()));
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

        binding.compareBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);
            showCompareDialog();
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

    private void showCompareDialog() {
        if (object == null) return;

        android.view.View dialogView = android.view.LayoutInflater.from(this)
                .inflate(R.layout.dialog_compare_select, null);

        android.widget.EditText searchInput = dialogView.findViewById(R.id.searchInput);
        android.widget.ListView listView = dialogView.findViewById(R.id.suggestionsList);
        android.widget.ProgressBar loadingBar = dialogView.findViewById(R.id.loadingBar);

        ArrayList<CarDomain> allCars = new ArrayList<>();
        ArrayList<CarDomain> displayList = new ArrayList<>();

        android.widget.ArrayAdapter<CarDomain> adapter = new android.widget.ArrayAdapter<CarDomain>(
                this, android.R.layout.simple_list_item_2, android.R.id.text1, displayList) {
            @Override
            public android.view.View getView(int position, android.view.View convertView, android.view.ViewGroup parent) {
                android.view.View view = super.getView(position, convertView, parent);
                CarDomain car = displayList.get(position);
                android.widget.TextView t1 = view.findViewById(android.R.id.text1);
                android.widget.TextView t2 = view.findViewById(android.R.id.text2);
                t1.setText(car.getTitle());
                t2.setText("VND " + NumberFormat.getNumberInstance(new Locale("vi","VN")).format(car.getPrice()));
                return view;
            }
        };
        listView.setAdapter(adapter);

        android.app.AlertDialog dialog = new android.app.AlertDialog.Builder(this)
                .setView(dialogView)
                .setNegativeButton("Cancel", (d, w) -> {
                })
                .create();
        dialog.show();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        }

        android.widget.Button negativeButton = dialog.getButton(android.app.AlertDialog.BUTTON_NEGATIVE);
        if (negativeButton != null) {
            negativeButton.setTextColor(getResources().getColor(R.color.red, getTheme()));
        }

        loadingBar.setVisibility(View.VISIBLE);
        DatabaseReference carsRef = database.getReference("Cars");
        carsRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@androidx.annotation.NonNull DataSnapshot snapshot) {
                allCars.clear();
                for (DataSnapshot child : snapshot.getChildren()) {
                    CarDomain car = child.getValue(CarDomain.class);
                    if (car == null) continue;
                    if (object.getId() != null && car.getId() != null && object.getId().equals(car.getId())) continue;
                    if (object.getTitle() != null && car.getTitle() != null && object.getTitle().equals(car.getTitle())) continue;
                    allCars.add(car);
                }

                final ArrayList<CarDomain> suggestions = new ArrayList<>();
                ArrayList<CarDomain> sorted = new ArrayList<>(allCars);
                Collections.sort(sorted, new Comparator<CarDomain>() {
                    @Override
                    public int compare(CarDomain a, CarDomain b) {
                        double sa = similarityScore(object, a);
                        double sb = similarityScore(object, b);
                        return Double.compare(sb, sa);
                    }
                });
                for (int i = 0; i < Math.min(3, sorted.size()); i++) {
                    suggestions.add(sorted.get(i));
                }

                displayList.clear();
                displayList.addAll(suggestions);
                adapter.notifyDataSetChanged();
                loadingBar.setVisibility(View.GONE);

                searchInput.addTextChangedListener(new android.text.TextWatcher() {
                    @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                    @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                    @Override
                    public void afterTextChanged(android.text.Editable s) {
                        String q = s.toString().toLowerCase(Locale.US).trim();
                        displayList.clear();
                        if (q.isEmpty()) {
                            displayList.addAll(suggestions);
                        } else {
                            for (CarDomain car : allCars) {
                                String title = car.getTitle() != null ? car.getTitle().toLowerCase(Locale.US) : "";
                                String brand = inferBrand(car.getTitle()).toLowerCase(Locale.US);
                                if (title.contains(q) || brand.contains(q)) {
                                    displayList.add(car);
                                }
                            }
                            Collections.sort(displayList, new Comparator<CarDomain>() {
                                @Override
                                public int compare(CarDomain a, CarDomain b) {
                                    double sa = similarityScore(object, a);
                                    double sb = similarityScore(object, b);
                                    return Double.compare(sb, sa);
                                }
                            });
                        }
                        adapter.notifyDataSetChanged();
                    }
                });

                listView.setOnItemClickListener((parent, view, position, id) -> {
                    CarDomain selected = displayList.get(position);
                    Intent intent = new Intent(DetailActivity.this, CompareActivity.class);
                    intent.putExtra("car1", object);
                    intent.putExtra("car2", selected);
                    startActivity(intent);
                    dialog.dismiss();
                });
            }

            @Override
            public void onCancelled(@androidx.annotation.NonNull DatabaseError error) {
                loadingBar.setVisibility(View.GONE);
                Toast.makeText(DetailActivity.this, "Failed to load cars", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String inferBrand(String title) {
        if (title == null || title.isEmpty()) return "";
        String[] parts = title.split("\\s+");
        return parts.length > 0 ? parts[0] : title;
    }

    private int parseSeats(String capacity) {
        if (capacity == null) return -1;
        Pattern p = Pattern.compile("(\\d+)");
        Matcher m = p.matcher(capacity);
        if (m.find()) {
            try { return Integer.parseInt(m.group(1)); } catch (Exception ignored) {}
        }
        return -1;
    }

    private double similarityScore(CarDomain base, CarDomain other) {
        double score = 0;
        // Price similarity (closer is better; within 20% gets high score)
        double p1 = base.getPrice();
        double p2 = other.getPrice();
        if (p1 > 0 && p2 > 0) {
            double diff = Math.abs(p1 - p2) / p1;
            if (diff < 0.1) score += 5;
            else if (diff < 0.2) score += 3;
            else if (diff < 0.3) score += 1;
        }

        // Brand match inferred from title first token
        String b1 = inferBrand(base.getTitle()).toLowerCase(Locale.US);
        String b2 = inferBrand(other.getTitle()).toLowerCase(Locale.US);
        if (!b1.isEmpty() && b1.equals(b2)) score += 3;

        // Capacity / seats closeness
        int s1 = parseSeats(base.getTotalCapacity());
        int s2 = parseSeats(other.getTotalCapacity());
        if (s1 > 0 && s2 > 0) {
            int seatDiff = Math.abs(s1 - s2);
            if (seatDiff == 0) score += 3;
            else if (seatDiff == 1) score += 2;
            else if (seatDiff == 2) score += 1;
        }

        // Engine output or highest speed closeness (optional minor influence)
        try {
            int e1 = parseSeats(base.getEngineOutput());
            int e2 = parseSeats(other.getEngineOutput());
            if (e1 > 0 && e2 > 0) {
                int de = Math.abs(e1 - e2);
                if (de < 50) score += 1;
            }
        } catch (Exception ignored) {}

        return score;
    }
}
