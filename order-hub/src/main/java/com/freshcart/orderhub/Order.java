package com.freshcart.orderhub;

public record Order(String id, String customer, String country, double amount, Double price) {

    public Order(String id, String customer, String country, double amount) {
        this(id, customer, country, amount, null);
    }

    public Order withPrice(Double newPrice) {
        return new Order(id, customer, country, amount, newPrice);
    }
}
