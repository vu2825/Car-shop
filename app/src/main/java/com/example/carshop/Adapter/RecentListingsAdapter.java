package com.example.carshop.Adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.carshop.Domain.CarDomain;
import com.example.carshop.R;
import com.example.carshop.databinding.ItemRecentListingBinding;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class RecentListingsAdapter extends RecyclerView.Adapter<RecentListingsAdapter.RecentListingViewHolder> {

    private final ArrayList<CarDomain> items = new ArrayList<>();
    private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(Locale.US);

    public void setItems(List<CarDomain> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RecentListingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemRecentListingBinding binding = ItemRecentListingBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new RecentListingViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull RecentListingViewHolder holder, int position) {
        holder.bind(items.get(position), currencyFormat);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class RecentListingViewHolder extends RecyclerView.ViewHolder {
        private final ItemRecentListingBinding binding;

        RecentListingViewHolder(ItemRecentListingBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(CarDomain car, NumberFormat currencyFormat) {
            binding.recentListingTitle.setText(car.getTitle() == null ? "Untitled listing" : car.getTitle());
            String listingId = car.getId() == null ? "N/A" : car.getId();
            String description = car.getDescription();
            binding.recentListingSubtitle.setText(
                    description == null || description.trim().isEmpty()
                            ? "Listing ID: " + listingId
                            : description);
            binding.recentListingPrice.setText(currencyFormat.format(car.getPrice()));

            Glide.with(binding.getRoot().getContext())
                    .load(car.getPicUrl())
                    .placeholder(R.drawable.placeholder_car)
                    .error(R.drawable.placeholder_car)
                    .into(binding.recentListingImage);
        }
    }
}

