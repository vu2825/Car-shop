package com.example.carshop.Domain;

import java.util.ArrayList;
/**
 * Simple in-memory cart store to keep cart state while the app is alive.
 */
public class CartManager {

    private static CartManager instance;
    private final ArrayList<CartItem> cartItems = new ArrayList<>();

    private CartManager() {
    }

    public static synchronized CartManager getInstance() {
        if (instance == null) {
            instance = new CartManager();
        }
        return instance;
    }

    public ArrayList<CartItem> getCartItems() {
        return cartItems;
    }

    public void addToCart(CarDomain car) {
        if (car == null) return;

        for (CartItem item : cartItems) {
            if (item.getCar() != null && item.getCar().getTitle().equals(car.getTitle())) {
                item.setQuantity(item.getQuantity() + 1);
                return;
            }
        }
        cartItems.add(new CartItem(car, 1));
    }

    public void removeFromCart(CarDomain car) {
        if (car == null) return;
        for (int i = 0; i < cartItems.size(); i++) {
            CarDomain current = cartItems.get(i).getCar();
            if (current != null && current.getTitle().equals(car.getTitle())) {
                cartItems.remove(i);
                return;
            }
        }
    }

    public void clear() {
        cartItems.clear();
    }

    public boolean isEmpty() {
        return cartItems.isEmpty();
    }
}


