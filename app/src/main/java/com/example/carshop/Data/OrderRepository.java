package com.example.carshop.Data;

import androidx.annotation.NonNull;

import com.example.carshop.Domain.CarDomain;
import com.example.carshop.Domain.CartDomain;
import com.example.carshop.Domain.OrderDomain;
import com.example.carshop.Domain.OrderStatus;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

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

    private static DatabaseReference carsRef() {
        return FirebaseDatabase.getInstance().getReference("Cars");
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

        DatabaseReference orderRef = ordersRef().child(orderId);
        orderRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                OrderDomain order = parseOrder(snapshot);
                if (order == null) {
                    if (callback != null) {
                        callback.onError("Order not found");
                    }
                    return;
                }

                String oldStatus = order.getStatus();

                // First update status field
                orderRef.child("status")
                        .setValue(newStatus)
                        .addOnSuccessListener(unused -> {
                            // Adjust inventory only when status meaningfully changes
                            if (!newStatus.equalsIgnoreCase(oldStatus)) {
                                handleInventoryAdjustment(order, oldStatus, newStatus);
                            }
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
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (callback != null) {
                    callback.onError(error.getMessage());
                }
            }
        });
    }

    private static OrderDomain parseOrder(DataSnapshot snap) {
        if (snap == null) return null;
        OrderDomain order = new OrderDomain();
        order.setId(snap.getKey());
        Object status = snap.child("status").getValue();
        order.setStatus(status == null ? null : status.toString());
        Object itemsNode = snap.child("items").getValue();
        java.util.ArrayList<CartDomain> items = new java.util.ArrayList<>();
        for (DataSnapshot itemSnap : snap.child("items").getChildren()) {
            CartDomain cd = parseCart(itemSnap);
            if (cd != null) items.add(cd);
        }
        order.setItems(items);
        return order;
    }

    private static CartDomain parseCart(DataSnapshot snap) {
        if (snap == null) return null;
        CartDomain cart = new CartDomain();
        Object q = snap.child("quantity").getValue();
        int qty = 0;
        if (q instanceof Number) qty = ((Number) q).intValue();
        else if (q instanceof String) { try { qty = (int) Double.parseDouble(((String) q).trim().replace(",", "")); } catch (Exception ignored) {} }
        cart.setQuantity(qty);
        cart.setCar(parseCar(snap.child("car")));
        return cart;
    }

    private static CarDomain parseCar(DataSnapshot snap) {
        if (snap == null || !snap.exists()) return null;
        CarDomain car = new CarDomain();
        Object id = snap.child("id").getValue();
        car.setId(id == null ? null : id.toString());
        Object title = snap.child("title").getValue();
        car.setTitle(title == null ? null : title.toString());
        Object stock = snap.child("stockQuantity").getValue();
        if (stock instanceof Number) car.setStockQuantity(((Number) stock).intValue());
        else if (stock instanceof String) {
            try { car.setStockQuantity((int) Double.parseDouble(((String) stock).trim().replace(",", ""))); } catch (Exception ignored) {}
        }
        Object sold = snap.child("totalSold").getValue();
        if (sold instanceof Number) car.setTotalSold(((Number) sold).intValue());
        else if (sold instanceof String) {
            try { car.setTotalSold((int) Double.parseDouble(((String) sold).trim().replace(",", ""))); } catch (Exception ignored) {}
        }
        return car;
    }

    private static void handleInventoryAdjustment(OrderDomain order, String oldStatus, String newStatus) {
        if (order.getItems() == null || order.getItems().isEmpty()) return;

        boolean fromActiveToDelivered =
                (OrderStatus.isPlaced(oldStatus) || OrderStatus.isProcessing(oldStatus)) &&
                        OrderStatus.isDelivered(newStatus);

        boolean fromActiveToCancelled =
                (OrderStatus.isPlaced(oldStatus) || OrderStatus.isProcessing(oldStatus)) &&
                        OrderStatus.CANCELLED.equalsIgnoreCase(newStatus);

        if (!fromActiveToDelivered && !fromActiveToCancelled) {
            return;
        }

        for (CartDomain cartItem : order.getItems()) {
            if (cartItem == null || cartItem.getCar() == null || cartItem.getCar().getId() == null) continue;
            String carId = cartItem.getCar().getId();
            int quantity = cartItem.getQuantity();

            carsRef().child(carId).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    CarDomain car = parseCar(snapshot);
                    if (car == null) return;

                    int currentStock = car.getStockQuantity();
                    int totalSold = car.getTotalSold();

                    if (fromActiveToDelivered) {
                        currentStock = Math.max(0, currentStock - quantity);
                        totalSold += quantity;
                    } else if (fromActiveToCancelled) {
                        currentStock += quantity;
                        totalSold = Math.max(0, totalSold - quantity);
                    }

                    HashMap<String, Object> updates = new HashMap<>();
                    updates.put("stockQuantity", currentStock);
                    updates.put("totalSold", totalSold);

                    carsRef().child(carId).updateChildren(updates);
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    // Ignore inventory update failure for now
                }
            });
        }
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
