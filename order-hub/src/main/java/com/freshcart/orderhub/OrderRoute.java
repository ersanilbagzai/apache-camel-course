package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class OrderRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("timer:order?repeatCount=1")
            .routeId("new-order")
            .setBody(constant("2 kg apples"))
            .setHeader("customer", constant("C42"))
            .process(exchange -> {
                String body = exchange.getMessage().getBody(String.class);
                String customer = exchange.getMessage().getHeader("customer", String.class);
                exchange.getMessage().setBody(customer + " ordered " + body);
            })
            .log("After the processor: ${body}")
            .bean(OrderService.class, "clean")
            .log("After clean: ${body}")
            .bean("orderService", "tag(${body}, 'VIP')")
            .log("After tag: ${body}")
            .bean(OrderService.class, "audit")
            .log("After audit: ${body}");
    }
}
