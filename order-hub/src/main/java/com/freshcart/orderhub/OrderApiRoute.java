package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class OrderApiRoute extends RouteBuilder {

    @Override
    public void configure() {
        restConfiguration().contextPath("/api");

        rest("/orders")
            .get("/{id}").to("direct:getOrder")
            .get().to("direct:listOrders")
            .post().to("direct:newOrder");

        from("direct:getOrder")
            .routeId("get-order")
            .setBody(simple("Order ${header.id}"));

        from("direct:listOrders")
            .routeId("list-orders")
            .setBody(simple("Orders of country ${header.country}"));

        from("direct:newOrder")
            .routeId("new-order")
            .log("New order: ${body}")
            .setBody(constant("Order received"));
    }
}
