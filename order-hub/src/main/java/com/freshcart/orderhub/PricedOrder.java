package com.freshcart.orderhub;

public record PricedOrder(Order order, Price delivery, String discount) {
}
