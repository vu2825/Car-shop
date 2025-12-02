package com.example.carshop.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.carshop.Domain.CartDomain;
import com.example.carshop.Domain.OrderDomain;
import com.example.carshop.Domain.OrderStatus;
import com.example.carshop.databinding.ItemOrderBinding;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class OrdersAdapter extends RecyclerView.Adapter<OrdersAdapter.OrderViewHolder> {
    public interface OnOrderActionListener {
        void onReviewRequested(OrderDomain order);

        void onBuyAgain(OrderDomain order);

        void onChangeAddress(OrderDomain order);

        void onCancelOrder(OrderDomain order);
    }

    private final ArrayList<OrderDomain> items = new ArrayList<>();
    private final OnOrderActionListener listener;
    private final NumberFormat numberFormatter = NumberFormat.getNumberInstance(new Locale("vi","VN"));
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy", Locale.US);

    public OrdersAdapter(OnOrderActionListener listener) {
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
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemOrderBinding binding = ItemOrderBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new OrderViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        OrderDomain order = items.get(position);
        holder.bind(order);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    class OrderViewHolder extends RecyclerView.ViewHolder {
        private final ItemOrderBinding binding;

        OrderViewHolder(ItemOrderBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(OrderDomain order) {
            binding.orderIdTxt.setText(formatOrderId(order.getId()));
            binding.statusChip.setText(OrderStatus.toDisplayLabel(order.getStatus()));
            binding.orderDateTxt.setText(String.format(
                    Locale.US,
                    "Placed on %s",
                    dateFormat.format(new Date(order.getCreatedAt()))
            ));
            binding.itemsSummaryTxt.setText(buildItemSummary(order.getItems()));
            binding.orderTotalTxt.setText("VND " + numberFormatter.format(order.getTotal()));

            boolean isDelivered = OrderStatus.isDelivered(order.getStatus());
            boolean isCancellable = OrderStatus.isPlaced(order.getStatus()) || OrderStatus.isProcessing(order.getStatus());

            if (order.hasReview()) {
                binding.reviewSummaryGroup.setVisibility(View.VISIBLE);
                Float rating = order.getReviewRating();
                binding.reviewRatingBar.setRating(rating == null ? 0 : rating);
                String comment = order.getReviewComment();
                if (comment == null || comment.trim().isEmpty()) {
                    binding.reviewCommentTxt.setText("No comment provided.");
                } else {
                    binding.reviewCommentTxt.setText(comment);
                }
            } else {
                binding.reviewSummaryGroup.setVisibility(View.GONE);
            }

            binding.reviewBtn.setVisibility(isDelivered && !order.hasReview() ? View.VISIBLE : View.GONE);
            binding.buyAgainBtn.setVisibility(isDelivered ? View.VISIBLE : View.GONE);
            binding.changeAddressBtn.setVisibility(isCancellable ? View.VISIBLE : View.GONE);
            binding.cancelOrderBtn.setVisibility(isCancellable ? View.VISIBLE : View.GONE);


            binding.reviewBtn.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onReviewRequested(order);
                }
            });
            binding.buyAgainBtn.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onBuyAgain(order);
                }
            });

            binding.changeAddressBtn.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onChangeAddress(order);
                }
            });

            binding.cancelOrderBtn.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onCancelOrder(order);
                }
            });
        }

        private String buildItemSummary(List<CartDomain> items) {
            if (items == null || items.isEmpty()) {
                return "No items";
            }
            ArrayList<String> parts = new ArrayList<>();
            for (CartDomain cartItem : items) {
                if (cartItem.getCar() == null) continue;
                String title = cartItem.getCar().getTitle();
                int qty = cartItem.getQuantity();
                parts.add(qty + " × " + (title != null ? title : "Car"));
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
