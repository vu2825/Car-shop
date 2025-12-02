package com.example.carshop.Adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.request.RequestOptions;
import com.example.carshop.Domain.CartDomain;
import com.example.carshop.databinding.ViewholderCartBinding;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Locale;

public class CartAdapter extends RecyclerView.Adapter<CartAdapter.ViewHolder> {
    ArrayList<CartDomain> items;
    Context context;
    private OnCartChangeListener cartChangeListener;

    public interface OnCartChangeListener {
        void onCartChanged();
    }

    public CartAdapter(ArrayList<CartDomain> items) {
        this.items = items;
    }

    public void setOnCartChangeListener(OnCartChangeListener listener) {
        this.cartChangeListener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        ViewholderCartBinding binding = ViewholderCartBinding.inflate(LayoutInflater.from(context), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        CartDomain item = items.get(position);
        holder.binding.titleTxt.setText(item.getCar().getTitle());
        NumberFormat fmt = NumberFormat.getNumberInstance(new Locale("vi","VN"));
        holder.binding.priceTxt.setText("VND " + fmt.format(item.getCar().getPrice()));
        holder.binding.quantityTxt.setText(String.valueOf(item.getQuantity()));

        Glide.with(context)
                .load(item.getCar().getPicUrl())
                .apply(new RequestOptions().transform(new CenterCrop()))
                .into(holder.binding.pic);

        holder.binding.plusBtn.setOnClickListener(v -> {
            int currentQuantity = item.getQuantity();
            item.setQuantity(currentQuantity + 1);
            holder.binding.quantityTxt.setText(String.valueOf(item.getQuantity()));
            notifyItemChanged(holder.getBindingAdapterPosition());
            if (cartChangeListener != null) {
                cartChangeListener.onCartChanged();
            }
        });

        holder.binding.minusBtn.setOnClickListener(v -> {
            int currentQuantity = item.getQuantity();
            if (currentQuantity > 1) {
                item.setQuantity(currentQuantity - 1);
                holder.binding.quantityTxt.setText(String.valueOf(item.getQuantity()));
                notifyItemChanged(holder.getBindingAdapterPosition());
                if (cartChangeListener != null) {
                    cartChangeListener.onCartChanged();
                }
            }
        });

        holder.binding.deleteBtn.setOnClickListener(v -> {
            int currentPosition = holder.getBindingAdapterPosition();
            if (currentPosition != RecyclerView.NO_POSITION) {
                items.remove(currentPosition);
                notifyItemRemoved(currentPosition);
                if (cartChangeListener != null) {
                    cartChangeListener.onCartChanged();
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ViewholderCartBinding binding;

        public ViewHolder(ViewholderCartBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}

