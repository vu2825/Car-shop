package com.example.carshop.Activity;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.carshop.Domain.CarDomain;
import com.example.carshop.Domain.CartDomain;
import com.example.carshop.Domain.OrderDomain;
import com.example.carshop.R;
import com.example.carshop.databinding.ActivityAdminReviewChartBinding;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class AdminReviewChartActivity extends BaseActivity {

    private ActivityAdminReviewChartBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminReviewChartBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.backBtn.setOnClickListener(v -> {
            Animation flash = AnimationUtils.loadAnimation(this, R.anim.flash);
            v.startAnimation(flash);

            finish();
        });

        loadReviewsChart();
    }

    private void loadReviewsChart() {
        DatabaseReference ordersRef = database.getReference("orders");
        ordersRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Map<String, ProductReviewStats> statsByCarId = new HashMap<>();

                for (DataSnapshot child : snapshot.getChildren()) {
                    OrderDomain order = parseOrder(child);
                    if (order == null || order.getItems() == null) continue;

                    Float reviewRating = order.getReviewRating();
                    boolean hasReview = order.hasReview();

                    for (CartDomain item : order.getItems()) {
                        if (item == null || item.getCar() == null) continue;
                        String carId = item.getCar().getId();
                        String title = item.getCar().getTitle();
                        if (carId == null && title == null) continue;
                        String key = carId != null ? carId : title;

                        ProductReviewStats stats = statsByCarId.get(key);
                        if (stats == null) {
                            stats = new ProductReviewStats();
                            stats.title = title != null ? title : "Car";
                            statsByCarId.put(key, stats);
                        }

                        if (hasReview && reviewRating != null) {
                            stats.ratingSum += reviewRating;
                            stats.reviewCount += 1;
                        }
                    }
                }

                renderBars(new ArrayList<>(statsByCarId.values()));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        });
    }

    private void renderBars(ArrayList<ProductReviewStats> stats) {
        if (stats.isEmpty()) return;
        double maxScore = 0;
        for (ProductReviewStats s : stats) {
            double avg = s.reviewCount > 0 ? s.ratingSum / s.reviewCount : 0;
            double score = avg * s.reviewCount;
            if (score > maxScore) maxScore = score;
        }

        for (ProductReviewStats s : stats) {
            double avg = s.reviewCount > 0 ? s.ratingSum / s.reviewCount : 0;
            double score = avg * s.reviewCount;
            double ratio = maxScore > 0 ? (score / maxScore) : 0;
            addBar(s.title, avg, s.reviewCount, ratio);
        }
    }

    private OrderDomain parseOrder(DataSnapshot snap) {
        if (snap == null) return null;
        OrderDomain order = new OrderDomain();
        order.setId(snap.getKey());
        Object rr = snap.child("reviewRating").getValue();
        if (rr instanceof Number) {
            order.setReviewRating(((Number) rr).floatValue());
        } else if (rr instanceof String) {
            try { order.setReviewRating(Float.parseFloat(((String) rr).trim())); } catch (Exception ignored) {}
        }
        ArrayList<CartDomain> items = new ArrayList<>();
        for (DataSnapshot itemSnap : snap.child("items").getChildren()) {
            CartDomain cd = parseCart(itemSnap);
            if (cd != null) items.add(cd);
        }
        order.setItems(items);
        return order;
    }

    private CartDomain parseCart(DataSnapshot snap) {
        if (snap == null) return null;
        CartDomain cart = new CartDomain();
        Object q = snap.child("quantity").getValue();
        int qty = 0;
        if (q instanceof Number) qty = ((Number) q).intValue();
        else if (q instanceof String) { try { qty = (int) Double.parseDouble(((String) q).trim()); } catch (Exception ignored) {} }
        cart.setQuantity(qty);
        DataSnapshot carSnap = snap.child("car");
        cart.setCar(parseCar(carSnap));
        return cart;
    }

    private CarDomain parseCar(DataSnapshot snap) {
        if (snap == null || !snap.exists()) return null;
        CarDomain car = new CarDomain();
        Object id = snap.child("id").getValue();
        car.setId(id == null ? null : id.toString());
        Object title = snap.child("title").getValue();
        car.setTitle(title == null ? null : title.toString());
        return car;
    }

    private void addBar(String title, double avgRating, int reviewCount, double ratio) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowParams.bottomMargin = dp(12);
        row.setLayoutParams(rowParams);

        TextView label = new TextView(this);
        label.setText(title + "  •  avg " + String.format(java.util.Locale.getDefault(), "%.1f", avgRating) +
                "  •  reviews " + reviewCount);
        label.setTextColor(Color.WHITE);
        label.setTextSize(14);
        row.addView(label);

        View bar = new View(this);
        int fullWidth = binding.chartContainer.getWidth() > 0 ? binding.chartContainer.getWidth() : dp(300);
        int barWidth = (int) Math.max(dp(40), fullWidth * ratio);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(barWidth, dp(10));
        barParams.topMargin = dp(6);
        bar.setLayoutParams(barParams);
        bar.setBackgroundColor(Color.parseColor("#2196F3"));
        row.addView(bar);

        binding.chartContainer.addView(row);
    }

    private int dp(int value) {
        float scale = getResources().getDisplayMetrics().density;
        return (int) (value * scale);
    }

    private static class ProductReviewStats {
        String title;
        double ratingSum;
        int reviewCount;
    }
}
