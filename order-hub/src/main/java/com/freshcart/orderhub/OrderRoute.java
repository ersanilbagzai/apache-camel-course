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
            .setHeader("amount", constant(120))
            .log("${body} for ${header.customer} on ${date:now:yyyy-MM-dd}")
            .log("Route ${routeId}, exchange ${exchangeId}")
            .log("In capitals: ${body.toUpperCase()}, length: ${body.length()}")
            .setHeader("big", simple("${header.amount} > 100", Boolean.class))
            .log("Big order: ${header.big}")
            .setBody(simple("Order of ${header.customer}: ${body}"))
            .log("${body}");
    }
}
