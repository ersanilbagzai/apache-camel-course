package com.freshcart.orderhub;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.apache.camel.Header;
import org.springframework.stereotype.Component;

@Component
public class OrderStore {

    private final Map<String, Order> orders = new ConcurrentHashMap<>();

    public Order save(Order order) {
        orders.put(order.id(), order);
        return order;
    }

    public Order find(@Header("id") String id) {
        return orders.get(id);
    }

    public List<Order> byCountry(@Header("country") String country) {
        return orders.values().stream()
                .filter(order -> country == null || country.equals(order.country()))
                .toList();
    }
}
