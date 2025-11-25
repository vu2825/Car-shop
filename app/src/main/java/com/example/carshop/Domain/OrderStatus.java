package com.example.carshop.Domain;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class OrderStatus {
    public static final String PLACED = "PLACED";
    public static final String PROCESSING = "PROCESSING";
    public static final String SHIPPING = "SHIPPING";
    public static final String DELIVERED = "DELIVERED";
    public static final String CANCELLED = "CANCELLED";

    private OrderStatus() {
    }

    public static List<String> allStatuses() {
        return Arrays.asList(PLACED, PROCESSING, SHIPPING, DELIVERED, CANCELLED);
    }

    public static boolean isPlaced(String status) {
        return PLACED.equalsIgnoreCase(status);
    }

    public static boolean isProcessing(String status) {
        return PROCESSING.equalsIgnoreCase(status);
    }

    public static boolean isDelivered(String status) {
        return DELIVERED.equalsIgnoreCase(status);
    }

    public static String toDisplayLabel(String rawStatus) {
        if (rawStatus == null || rawStatus.isEmpty()) {
            return "";
        }
        String normalized = rawStatus.toLowerCase(Locale.US);
        switch (normalized) {
            case "placed":
                return "Placed";
            case "processing":
                return "Processing";
            case "shipping":
                return "Shipping";
            case "delivered":
                return "Delivered";
            case "cancelled":
                return "Cancelled";
            default:
                return rawStatus;
        }
    }
}
