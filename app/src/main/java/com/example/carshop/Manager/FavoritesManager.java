package com.example.carshop.Manager;

import com.example.carshop.Domain.CarDomain;

import java.util.ArrayList;

/**
 * Singleton manager for favorites list
 */
public class FavoritesManager {
    private static FavoritesManager instance;
    private final ArrayList<CarDomain> favorites = new ArrayList<>();

    private FavoritesManager() {
    }

    public static synchronized FavoritesManager getInstance() {
        if (instance == null) {
            instance = new FavoritesManager();
        }
        return instance;
    }

    public ArrayList<CarDomain> getFavorites() {
        return favorites;
    }

    public void addToFavorites(CarDomain car) {
        if (car == null) return;
        
        // Check if already in favorites
        for (CarDomain favorite : favorites) {
            if (favorite.getTitle().equals(car.getTitle())) {
                return; // Already in favorites
            }
        }
        favorites.add(car);
    }

    public void removeFromFavorites(CarDomain car) {
        if (car == null) return;
        for (int i = 0; i < favorites.size(); i++) {
            if (favorites.get(i).getTitle().equals(car.getTitle())) {
                favorites.remove(i);
                return;
            }
        }
    }

    public boolean isFavorite(CarDomain car) {
        if (car == null) return false;
        for (CarDomain favorite : favorites) {
            if (favorite.getTitle().equals(car.getTitle())) {
                return true;
            }
        }
        return false;
    }

    public int getCount() {
        return favorites.size();
    }

    public boolean isEmpty() {
        return favorites.isEmpty();
    }

    public void clear() {
        favorites.clear();
    }
}

