package com.freshcart.orderhub;

public record Order(String id, String customer, String country, double amount) {
}
