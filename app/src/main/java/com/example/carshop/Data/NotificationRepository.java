package com.example.carshop.Data;

import com.example.carshop.Domain.Notification;
import com.google.firebase.database.FirebaseDatabase;

public class NotificationRepository {
    public static void addNotification(String message, String type) {
        FirebaseDatabase database = FirebaseDatabase.getInstance();
        Notification notification = new Notification(message, System.currentTimeMillis(), type);
        database.getReference("notifications").push().setValue(notification);
    }
}
