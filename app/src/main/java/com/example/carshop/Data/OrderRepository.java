package com.example.carshop.Data;

import com.example.carshop.Domain.OrderDomain;
import com.example.carshop.Domain.OrderStatus;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class OrderRepository {
    public interface OrderOperationCallback {
        void onSuccess();

        void onError(String message);
    }

    private static DatabaseReference ordersRef() {
        return FirebaseDatabase.getInstance().getReference("orders");
    }

    public static void createOrder(OrderDomain order, OrderOperationCallback callback) {
        DatabaseReference ref = ordersRef().push();
        order.setId(ref.getKey());
        ref.setValue(order)
                .addOnSuccessListener(unused -> {
                    if (callback != null) {
                        callback.onSuccess();
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) {
                        callback.onError(e.getMessage());
                    }
                });
    }

    public static void updateStatus(String orderId, String newStatus, OrderOperationCallback callback) {
        if (orderId == null) {
            if (callback != null) {
                callback.onError("Order id is missing");
            }
            return;
        }
        ordersRef().child(orderId).child("status")
                .setValue(newStatus)
                .addOnSuccessListener(unused -> {
                    if (callback != null) {
                        callback.onSuccess();
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) {
                        callback.onError(e.getMessage());
                    }
                });
    }

    public static void saveReview(String orderId, float rating, String comment, OrderOperationCallback callback) {
        if (orderId == null) {
            if (callback != null) {
                callback.onError("Order id is missing");
            }
            return;
        }
        DatabaseReference orderRef = ordersRef().child(orderId);
        orderRef.child("reviewRating").setValue(rating);
        orderRef.child("reviewComment").setValue(comment)
                .addOnSuccessListener(unused -> {
                    if (callback != null) {
                        callback.onSuccess();
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) {
                        callback.onError(e.getMessage());
                    }
                });
    }

    public static void updateOrderAddress(String orderId, String fullName, String phone, String address, String postalCode, String note, OrderOperationCallback callback) {
        if (orderId == null) {
            if (callback != null) {
                callback.onError("Order id is missing");
            }
            return;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("fullName", fullName);
        updates.put("phone", phone);
        updates.put("address", address);
        updates.put("postalCode", postalCode);
        updates.put("note", note);

        ordersRef().child(orderId).updateChildren(updates)
                .addOnSuccessListener(unused -> {
                    if (callback != null) {
                        callback.onSuccess();
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) {
                        callback.onError(e.getMessage());
                    }
                });
    }

    public static void cancelOrder(String orderId, String reason, OrderOperationCallback callback) {
        if (orderId == null) {
            if (callback != null) {
                callback.onError("Order id is missing");
            }
            return;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", OrderStatus.CANCELLED);
        updates.put("cancellationReason", reason);

        ordersRef().child(orderId).updateChildren(updates)
                .addOnSuccessListener(unused -> {
                    if (callback != null) {
                        callback.onSuccess();
                    }
                })
                .addOnFailureListener(e -> {
                    if (callback != null) {
                        callback.onError(e.getMessage());
                    }
                });
    }
}
