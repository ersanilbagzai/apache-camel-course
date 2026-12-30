package com.freshcart.orderhub;

import org.springframework.stereotype.Component;

@Component
public class OrderValidator {

    public Order toOrder(OrderLine line) {
        if (line.getAmount() == null || !line.getAmount().matches("\\d+(\\.\\d+)?")) {
            throw new InvalidOrderException("amount is not a number");
        }
        return new Order(line.getOrderId(), line.getCustomer(), line.getCountry(),
                Double.parseDouble(line.getAmount()));
    }

    public void checkOrder(Order order) {
        String reason = null;
        if (order == null) {
            reason = "order is missing";
        } else if (order.country() == null || order.country().isBlank()) {
            reason = "country is missing";
        } else if (order.amount() <= 0) {
            reason = "amount must be above zero";
        }
        if (reason != null) {
            throw new InvalidOrderException(reason);
        }
    }
}
