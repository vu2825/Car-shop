package com.example.carshop.Data;

import androidx.annotation.Nullable;

import com.example.carshop.Domain.CarDomain;
import com.example.carshop.Domain.CartDomain;
import com.example.carshop.Manager.CartManager;
import com.example.carshop.Manager.FavoritesManager;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles persisting and syncing user-specific data (favorites, cart, etc.) with Firebase.
 */
public class UserDataRepository {
    private static DatabaseReference userDataRef;
    private static ValueEventListener favoritesListener;
    private static ValueEventListener cartListener;
    private static String currentUserId;

    public static synchronized void startSync() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            stopSync();
            return;
        }
        if (user.getUid().equals(currentUserId) && favoritesListener != null && cartListener != null) {
            return; // already syncing this user
        }
        stopSync();
        currentUserId = user.getUid();
        userDataRef = FirebaseDatabase.getInstance()
                .getReference("userData")
                .child(currentUserId);
        attachFavoritesListener();
        attachCartListener();
    }

    public static synchronized void stopSync() {
        if (userDataRef != null) {
            if (favoritesListener != null) {
                userDataRef.child("favorites").removeEventListener(favoritesListener);
            }
            if (cartListener != null) {
                userDataRef.child("cart").removeEventListener(cartListener);
            }
        }
        favoritesListener = null;
        cartListener = null;
        userDataRef = null;
        currentUserId = null;
    }

    public static void saveFavorites(List<CarDomain> favorites) {
        DatabaseReference ref = getUserDataRef();
        if (ref == null) return;
        ref.child("favorites").setValue(favorites);
    }

    public static void saveCart(List<CartDomain> cartItems) {
        DatabaseReference ref = getUserDataRef();
        if (ref == null) return;
        ref.child("cart").setValue(cartItems);
    }

    private static void attachFavoritesListener() {
        if (userDataRef == null) return;
        favoritesListener = userDataRef.child("favorites").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                List<CarDomain> remoteFavorites = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    CarDomain car = child.getValue(CarDomain.class);
                    if (car != null) {
                        remoteFavorites.add(car);
                    }
                }
                FavoritesManager.getInstance().replaceFavorites(remoteFavorites, false);
            }

            @Override
            public void onCancelled(DatabaseError error) {
                // No-op
            }
        });
    }

    private static void attachCartListener() {
        if (userDataRef == null) return;
        cartListener = userDataRef.child("cart").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                List<CartDomain> remoteCart = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    CartDomain cartDomain = child.getValue(CartDomain.class);
                    if (cartDomain != null) {
                        remoteCart.add(cartDomain);
                    }
                }
                CartManager.getInstance().replaceCart(remoteCart, false);
            }

            @Override
            public void onCancelled(DatabaseError error) {
                // No-op
            }
        });
    }

    @Nullable
    private static DatabaseReference getUserDataRef() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            stopSync();
            return null;
        }
        if (userDataRef == null || !user.getUid().equals(currentUserId)) {
            currentUserId = user.getUid();
            userDataRef = FirebaseDatabase.getInstance()
                    .getReference("userData")
                    .child(currentUserId);
        }
        return userDataRef;
    }
}

