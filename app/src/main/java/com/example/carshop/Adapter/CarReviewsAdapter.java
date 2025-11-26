package com.example.carshop.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.carshop.Domain.OrderDomain;
import com.example.carshop.R;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CarReviewsAdapter extends RecyclerView.Adapter<CarReviewsAdapter.ReviewViewHolder> {

    private final ArrayList<OrderDomain> reviews = new ArrayList<>();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.US);

    public void setItems(List<OrderDomain> newItems) {
        reviews.clear();
        if (newItems != null) {
            reviews.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ReviewViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_car_review, parent, false);
        return new ReviewViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReviewViewHolder holder, int position) {
        holder.bind(reviews.get(position));
    }

    @Override
    public int getItemCount() {
        return reviews.size();
    }

    static class ReviewViewHolder extends RecyclerView.ViewHolder {
        private final TextView reviewerNameTxt;
        private final TextView reviewDateTxt;
        private final TextView reviewCommentTxt;
        private final RatingBar reviewRatingBar;

        ReviewViewHolder(@NonNull View itemView) {
            super(itemView);
            reviewerNameTxt = itemView.findViewById(R.id.reviewerNameTxt);
            reviewDateTxt = itemView.findViewById(R.id.reviewDateTxt);
            reviewCommentTxt = itemView.findViewById(R.id.reviewCommentTxt);
            reviewRatingBar = itemView.findViewById(R.id.reviewRatingBar);
        }

        void bind(OrderDomain order) {
            String name = order.getFullName();
            if (name == null || name.trim().isEmpty()) {
                name = order.getUserEmail() != null ? order.getUserEmail() : "User";
            }
            reviewerNameTxt.setText(name);

            long createdAt = order.getCreatedAt();
            if (createdAt > 0) {
                reviewDateTxt.setText(
                        new SimpleDateFormat("MMM dd, yyyy", Locale.US)
                                .format(new Date(createdAt))
                );
            } else {
                reviewDateTxt.setText("");
            }

            Float rating = order.getReviewRating();
            reviewRatingBar.setRating(rating == null ? 0 : rating);

            String comment = order.getReviewComment();
            if (comment == null || comment.trim().isEmpty()) {
                reviewCommentTxt.setText("No comment provided.");
            } else {
                reviewCommentTxt.setText(comment);
            }
        }
    }
}


