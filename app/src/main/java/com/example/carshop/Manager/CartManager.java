package com.example.carshop.Manager;

import com.example.carshop.Domain.CarDomain;
import com.example.carshop.Domain.CartDomain;

import java.util.ArrayList;
/**
 * Simple in-memory cart store to keep cart state while the app is alive.
 */
public class CartManager {

    private static CartManager instance;
    private final ArrayList<CartDomain> cartDomains = new ArrayList<>();

    private CartManager() {
    }

    public static synchronized CartManager getInstance() {
        if (instance == null) {
            instance = new CartManager();
        }
        return instance;
    }

    public ArrayList<CartDomain> getCartItems() {
        return cartDomains;
    }

    public void addToCart(CarDomain car) {
        if (car == null) return;

        for (CartDomain item : cartDomains) {
            if (item.getCar() != null && item.getCar().getTitle().equals(car.getTitle())) {
                item.setQuantity(item.getQuantity() + 1);
                return;
            }
        }
        cartDomains.add(new CartDomain(car, 1));
    }

    public void removeFromCart(CarDomain car) {
        if (car == null) return;
        for (int i = 0; i < cartDomains.size(); i++) {
            CarDomain current = cartDomains.get(i).getCar();
            if (current != null && current.getTitle().equals(car.getTitle())) {
                cartDomains.remove(i);
                return;
            }
        }
    }

    public void clear() {
        cartDomains.clear();
    }

    public boolean isEmpty() {
        return cartDomains.isEmpty();
    }
}


