package com.example.carshop.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.carshop.Domain.UserProfile;
import com.example.carshop.databinding.ItemAdminUserBinding;

import java.util.ArrayList;
import java.util.List;

public class AdminUsersAdapter extends RecyclerView.Adapter<AdminUsersAdapter.UserViewHolder> {
    public interface OnUserClickListener {
        void onUserClick(String uid, UserProfile profile);
    }

    public static class UserEntry {
        public final String uid;
        public final UserProfile profile;
        public UserEntry(String uid, UserProfile profile) {
            this.uid = uid;
            this.profile = profile;
        }
    }

    private final ArrayList<UserEntry> items = new ArrayList<>();
    private final OnUserClickListener listener;

    public AdminUsersAdapter(OnUserClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<UserEntry> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAdminUserBinding binding = ItemAdminUserBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new UserViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        UserEntry entry = items.get(position);
        String name = entry.profile == null ? "" : entry.profile.getFullName();
        String email = entry.profile == null ? "" : entry.profile.getEmail();
        holder.name.setText(name == null || name.isEmpty() ? "User" : name);
        holder.email.setText(email == null ? "" : email);
        String pic = entry.profile == null ? null : entry.profile.getProfilePictureUrl();
        if (pic != null && !pic.isEmpty()) {
            Glide.with(holder.avatar.getContext()).load(pic).into(holder.avatar);
        } else {
            holder.avatar.setImageResource(com.example.carshop.R.drawable.btn_4);
        }
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onUserClick(entry.uid, entry.profile);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class UserViewHolder extends RecyclerView.ViewHolder {
        ImageView avatar;
        TextView name;
        TextView email;
        UserViewHolder(ItemAdminUserBinding binding) {
            super(binding.getRoot());
            avatar = binding.userAvatar;
            name = binding.userNameTxt;
            email = binding.userEmailTxt;
        }
    }
}