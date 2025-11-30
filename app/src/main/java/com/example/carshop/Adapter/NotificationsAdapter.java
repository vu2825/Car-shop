package com.example.carshop.Adapter;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.carshop.Domain.Notification;
import com.example.carshop.R;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NotificationsAdapter extends RecyclerView.Adapter<NotificationsAdapter.ViewHolder> {

    private List<Notification> items;
    private final SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());

    public NotificationsAdapter(List<Notification> items) {
        this.items = items;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Notification notification = items.get(position);
        holder.messageTxt.setText(notification.getMessage());
        holder.timestampTxt.setText(sdf.format(new Date(notification.getTimestamp())));

        int color = Color.WHITE; // Default color
        if ("signup".equals(notification.getType())) {
            color = ContextCompat.getColor(holder.itemView.getContext(), R.color.green);
        } else if ("user_added".equals(notification.getType())) {
            color = ContextCompat.getColor(holder.itemView.getContext(), R.color.blue);
        } else if ("new_order".equals(notification.getType())) {
            color = ContextCompat.getColor(holder.itemView.getContext(), R.color.yellow);
        }
        holder.messageTxt.setTextColor(color);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView messageTxt, timestampTxt;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            messageTxt = itemView.findViewById(R.id.messageTxt);
            timestampTxt = itemView.findViewById(R.id.timestampTxt);
        }
    }
}
