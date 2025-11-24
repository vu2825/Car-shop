package com.example.carshop.Manager;

import com.example.carshop.Data.UserDataRepository;
import com.example.carshop.Domain.CarDomain;
import com.example.carshop.Domain.CartDomain;

import java.util.ArrayList;
import java.util.List;

/**
 * Simple in-memory cart store to keep cart state while the app is alive.
 * Now syncs with Firebase through {@link UserDataRepository}.
 */
public class CartManager {

    public interface OnCartChangedListener {
        void onCartChanged();
    }

    private static CartManager instance;
    private final ArrayList<CartDomain> cartDomains = new ArrayList<>();
    private final ArrayList<OnCartChangedListener> listeners = new ArrayList<>();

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

    public void addListener(OnCartChangedListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeListener(OnCartChangedListener listener) {
        listeners.remove(listener);
    }

    public void addToCart(CarDomain car) {
        addToCart(car, 1);
    }

    public void addToCart(CarDomain car, int quantity) {
        if (car == null || quantity <= 0) return;

        for (CartDomain item : cartDomains) {
            if (item.getCar() != null && item.getCar().getTitle().equals(car.getTitle())) {
                item.setQuantity(item.getQuantity() + quantity);
                persistAndNotify();
                return;
            }
        }
        cartDomains.add(new CartDomain(car, quantity));
        persistAndNotify();
    }

    public void removeFromCart(CarDomain car) {
        if (car == null) return;
        for (int i = 0; i < cartDomains.size(); i++) {
            CarDomain current = cartDomains.get(i).getCar();
            if (current != null && current.getTitle().equals(car.getTitle())) {
                cartDomains.remove(i);
                persistAndNotify();
                return;
            }
        }
    }

    public void clear() {
        cartDomains.clear();
        persistAndNotify();
    }

    public boolean isEmpty() {
        return cartDomains.isEmpty();
    }

    public void replaceCart(List<CartDomain> newCart, boolean notifyPersistence) {
        cartDomains.clear();
        if (newCart != null) {
            cartDomains.addAll(newCart);
        }
        if (notifyPersistence) {
            persistAndNotify();
        } else {
            notifyListeners();
        }
    }

    private void persistAndNotify() {
        UserDataRepository.saveCart(cartDomains);
        notifyListeners();
    }

    private void notifyListeners() {
        for (OnCartChangedListener listener : new ArrayList<>(listeners)) {
            listener.onCartChanged();
        }
    }
}
