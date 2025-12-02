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
import com.example.carshop.databinding.ViewholderCarsBinding;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Locale;

public class CarsAdapter extends RecyclerView.Adapter<CarsAdapter.ViewHolder> {
    private final ArrayList<CarDomain> items;
    Context context;
    private OnItemClickListener onItemClickListener;

    public interface OnItemClickListener {
        void onItemClick(CarDomain car);
    }

    public CarsAdapter(ArrayList<CarDomain> items) {
        this.items = items;
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.onItemClickListener = listener;
    }

    public void setItems(ArrayList<CarDomain> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CarsAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        ViewholderCarsBinding binding = ViewholderCarsBinding.inflate(LayoutInflater.from(context), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull CarsAdapter.ViewHolder holder, int position) {
        holder.binding.titleTxt.setText(items.get(position).getTitle());
        NumberFormat fmt = NumberFormat.getNumberInstance(new Locale("vi","VN"));
        holder.binding.priceTxt.setText("VND " + fmt.format(items.get(position).getPrice()));
        Glide.with(context)
                .load(items.get(position).getPicUrl())
                .apply(new RequestOptions().transform(new CenterCrop()))
                .into(holder.binding.pic);

        holder.itemView.setOnClickListener(v -> {
            if (onItemClickListener != null) {
                onItemClickListener.onItemClick(items.get(position));
            } else {
                // Default behavior: navigate to DetailActivity
                Intent intent = new Intent(context, DetailActivity.class);
                intent.putExtra("object", items.get(position));
                context.startActivity(intent);
            }
        });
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
