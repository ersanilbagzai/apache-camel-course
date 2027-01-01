package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class GreetingRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("timer:greeting?repeatCount=1")
            .routeId("greeting")
            .setBody(constant("Welcome to FreshCart"))
            .setHeader("customer", constant("C42"))
            .bean(GreetingService.class, "greet")
            .to("direct:print-greeting");

        from("direct:print-greeting")
            .routeId("print-greeting")
            .log("${body}");
    }
}
