package com.example.carshop.Manager;

import com.example.carshop.Data.UserDataRepository;
import com.example.carshop.Domain.CarDomain;

import java.util.ArrayList;
import java.util.List;

/**
 * Singleton manager for favorites list.
 * Persists changes via {@link UserDataRepository}.
 */
public class FavoritesManager {
    public interface OnFavoritesChangedListener {
        void onFavoritesChanged();
    }

    private static FavoritesManager instance;
    private final ArrayList<CarDomain> favorites = new ArrayList<>();
    private final ArrayList<OnFavoritesChangedListener> listeners = new ArrayList<>();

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

    public void addListener(OnFavoritesChangedListener listener) {
        if (listener != null && !listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public void removeListener(OnFavoritesChangedListener listener) {
        listeners.remove(listener);
    }

    public void addToFavorites(CarDomain car) {
        if (car == null) return;

        for (CarDomain favorite : favorites) {
            if (favorite.getTitle().equals(car.getTitle())) {
                return;
            }
        }
        favorites.add(car);
        persistAndNotify();
    }

    public void removeFromFavorites(CarDomain car) {
        if (car == null) return;
        for (int i = 0; i < favorites.size(); i++) {
            if (favorites.get(i).getTitle().equals(car.getTitle())) {
                favorites.remove(i);
                persistAndNotify();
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
        persistAndNotify();
    }

    public void replaceFavorites(List<CarDomain> newFavorites, boolean notifyPersistence) {
        favorites.clear();
        if (newFavorites != null) {
            favorites.addAll(newFavorites);
        }
        if (notifyPersistence) {
            persistAndNotify();
        } else {
            notifyListeners();
        }
    }

    private void persistAndNotify() {
        UserDataRepository.saveFavorites(favorites);
        notifyListeners();
    }

    private void notifyListeners() {
        for (OnFavoritesChangedListener listener : new ArrayList<>(listeners)) {
            listener.onFavoritesChanged();
        }
    }
}
