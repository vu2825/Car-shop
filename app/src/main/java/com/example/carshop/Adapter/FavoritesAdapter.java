package com.example.carshop.Adapter;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.request.RequestOptions;
import com.example.carshop.Activity.DetailActivity;
import com.example.carshop.Domain.CarDomain;
import com.example.carshop.Manager.FavoritesManager;
import com.example.carshop.databinding.ViewholderCarsBinding;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Locale;

public class FavoritesAdapter extends RecyclerView.Adapter<FavoritesAdapter.ViewHolder> {
    ArrayList<CarDomain> items;
    Context context;
    private OnFavoriteRemovedListener listener;

    public interface OnFavoriteRemovedListener {
        void onFavoriteRemoved();
    }

    public FavoritesAdapter(ArrayList<CarDomain> items) {
        this.items = items;
    }

    public void setOnFavoriteRemovedListener(OnFavoriteRemovedListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        ViewholderCarsBinding binding = ViewholderCarsBinding.inflate(LayoutInflater.from(context), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CarDomain car = items.get(position);
        holder.binding.titleTxt.setText(car.getTitle());
        NumberFormat fmt = NumberFormat.getNumberInstance(new Locale("vi","VN"));
        holder.binding.priceTxt.setText("VND " + fmt.format(car.getPrice()));
        Glide.with(context)
                .load(car.getPicUrl())
                .apply(new RequestOptions().transform(new CenterCrop()))
                .into(holder.binding.pic);

        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, DetailActivity.class);
            intent.putExtra("object", car);
            context.startActivity(intent);
        });

        // Add long press to remove from favorites
        holder.itemView.setOnLongClickListener(v -> {
            FavoritesManager favoritesManager = FavoritesManager.getInstance();
            favoritesManager.removeFromFavorites(car);
            items.remove(position);
            notifyItemRemoved(position);
            if (listener != null) {
                listener.onFavoriteRemoved();
            }
            return true;
        });

        if (holder.binding.favoriteRemoveBtn != null) {
            holder.binding.favoriteRemoveBtn.setVisibility(android.view.View.VISIBLE);
            holder.binding.favoriteRemoveBtn.setOnClickListener(v -> {
                FavoritesManager favoritesManager = FavoritesManager.getInstance();
                favoritesManager.removeFromFavorites(car);
                int adapterPosition = holder.getAdapterPosition();
                if (adapterPosition != RecyclerView.NO_POSITION) {
                    items.remove(adapterPosition);
                    notifyItemRemoved(adapterPosition);
                }
                if (listener != null) {
                    listener.onFavoriteRemoved();
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ViewholderCarsBinding binding;

        public ViewHolder(ViewholderCarsBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}

