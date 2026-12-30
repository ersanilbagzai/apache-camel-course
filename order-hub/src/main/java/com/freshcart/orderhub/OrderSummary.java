package com.freshcart.orderhub;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Component;

@Component
public class OrderSummary {

    public String toCsv(List<Order> orders) {
        double total = orders.stream().mapToDouble(Order::amount).sum();
        return "country,orders,total\n"
                + String.format(Locale.ROOT, "%s,%d,%.2f%n", orders.getFirst().country(), orders.size(), total);
    }
}
