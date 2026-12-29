package com.freshcart.orderhub;

import org.apache.camel.Exchange;
import org.apache.camel.Header;
import org.springframework.stereotype.Component;

@Component
public class OrderValidator {

    public void check(OrderLine line, Exchange exchange) {
        String reason = null;
        if (line.getCountry() == null || line.getCountry().isBlank()) {
            reason = "country is missing";
        } else if (line.getAmount() == null || !line.getAmount().matches("\\d+(\\.\\d+)?")) {
            reason = "amount is not a number";
        }
        int index = exchange.getProperty("CamelSplitIndex", Integer.class);
        exchange.getMessage().setHeader("valid", reason == null);
        exchange.getMessage().setHeader("reason", reason);
        exchange.getMessage().setHeader("line", index + 2);
    }

    public Order toOrder(OrderLine line) {
        return new Order(line.getOrderId(), line.getCustomer(), line.getCountry(),
                Double.parseDouble(line.getAmount()));
    }

    public void checkOrder(Order order, Exchange exchange) {
        String reason = null;
        if (order == null) {
            reason = "order is missing";
        } else if (order.country() == null || order.country().isBlank()) {
            reason = "country is missing";
        } else if (order.amount() <= 0) {
            reason = "amount must be above zero";
        }
        exchange.getMessage().setHeader("valid", reason == null);
        exchange.getMessage().setHeader("reason", reason);
    }

    public ApiError toError(@Header("reason") String reason) {
        return new ApiError(reason);
    }
}
