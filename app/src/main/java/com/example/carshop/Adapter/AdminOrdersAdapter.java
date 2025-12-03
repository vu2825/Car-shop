package com.example.carshop.Adapter;

import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.appcompat.view.ContextThemeWrapper;
import androidx.recyclerview.widget.RecyclerView;

import com.example.carshop.Domain.CartDomain;
import com.example.carshop.Domain.OrderDomain;
import com.example.carshop.Domain.OrderStatus;
import com.example.carshop.databinding.ItemAdminOrderBinding;
import com.example.carshop.R;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AdminOrdersAdapter extends RecyclerView.Adapter<AdminOrdersAdapter.AdminOrderViewHolder> {

    public interface OnAdminOrderActionListener {
        void onStatusChangeRequested(OrderDomain order, String newStatus);
        void onOrderSelected(OrderDomain order);
    }

    private final ArrayList<OrderDomain> items = new ArrayList<>();
    private final OnAdminOrderActionListener listener;
    private final NumberFormat numberFormatter = NumberFormat.getNumberInstance(new Locale("vi","VN"));
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.US);

    public AdminOrdersAdapter(OnAdminOrderActionListener listener) {
        this.listener = listener;
    }

    public void setItems(List<OrderDomain> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AdminOrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAdminOrderBinding binding = ItemAdminOrderBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new AdminOrderViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull AdminOrderViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class AdminOrderViewHolder extends RecyclerView.ViewHolder {
        private final ItemAdminOrderBinding binding;

        AdminOrderViewHolder(ItemAdminOrderBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(OrderDomain order) {
            binding.adminOrderIdTxt.setText(formatOrderId(order.getId()));
            binding.adminStatusChip.setText(OrderStatus.toDisplayLabel(order.getStatus()));
            String displayName = !TextUtils.isEmpty(order.getFullName()) ? order.getFullName() : order.getUserEmail();
            if (TextUtils.isEmpty(displayName)) {
                displayName = "Unknown customer";
            }
            binding.adminUserEmailTxt.setText("Customer: " + displayName);
            binding.adminOrderDateTxt.setText(dateFormat.format(new Date(order.getCreatedAt())));
            binding.adminItemsTxt.setText(buildItemSummary(order.getItems()));
            binding.adminTotalTxt.setText("VND " + numberFormatter.format(order.getTotal()));

            binding.changeStatusBtn.setOnClickListener(v -> showStatusMenu(v, order));
            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onOrderSelected(order);
                }
            });
        }

        private void showStatusMenu(android.view.View anchor, OrderDomain order) {
            ContextThemeWrapper themedContext = new ContextThemeWrapper(anchor.getContext(), R.style.PopupMenuDark);
            PopupMenu popupMenu = new PopupMenu(themedContext, anchor);
            for (String status : OrderStatus.allStatuses()) {
                final String newStatus = status;
                popupMenu.getMenu().add(OrderStatus.toDisplayLabel(status))
                        .setOnMenuItemClickListener(menuItem -> {
                            if (listener != null) {
                                listener.onStatusChangeRequested(order, newStatus);
                            }
                            return true;
                        });
            }
            popupMenu.show();
        }

        private String buildItemSummary(List<CartDomain> items) {
            if (items == null || items.isEmpty()) {
                return "No items";
            }
            ArrayList<String> parts = new ArrayList<>();
            for (CartDomain cartItem : items) {
                if (cartItem.getCar() == null) continue;
                String title = cartItem.getCar().getTitle();
                parts.add(cartItem.getQuantity() + " × " + (title == null ? "Car" : title));
            }
            return android.text.TextUtils.join(", ", parts);
        }

        private String formatOrderId(String orderId) {
            if (orderId == null || orderId.length() <= 6) {
                return "Order " + (orderId == null ? "" : "#" + orderId);
            }
            String suffix = orderId.substring(orderId.length() - 6);
            return "Order #" + suffix.toUpperCase(Locale.US);
        }
    }
}

