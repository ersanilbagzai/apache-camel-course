package com.freshcart.orderhub;

import java.util.Map;

import org.springframework.stereotype.Component;

@Component
public class OrderRow {

    public Order toOrder(Map<String, Object> row) {
        if (row == null) {
            return null;
        }
        return new Order((String) row.get("id"), (String) row.get("customer"), (String) row.get("country"),
                ((Number) row.get("amount")).doubleValue());
    }
}
