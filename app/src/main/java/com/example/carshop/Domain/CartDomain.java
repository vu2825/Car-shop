package com.example.carshop.Domain;

import java.io.Serializable;

public class CartDomain implements Serializable {
    private CarDomain car;
    private int quantity;

    public CartDomain() {
    }

    public CartDomain(CarDomain car, int quantity) {
        this.car = car;
        this.quantity = quantity;
    }

    public CarDomain getCar() {
        return car;
    }

    public void setCar(CarDomain car) {
        this.car = car;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public double getTotalPrice() {
        return car.getPrice() * quantity;
    }
}

