package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class HelloRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("timer:java?period=2000&delay=5000")
            .routeId("hello-java")
            .setBody(constant("Hello from Java"))
            .log("${body}")
            .to("log:orders");

        from("timer:orders?period=5000")
            .routeId("order-check")
            .setBody(constant("Checking for new orders"))
            .log("${body}");

        from("timer:init?repeatCount=1")
            .routeId("startup-check")
            .setBody(constant("Order Hub started"))
            .log("${body}");
    }
}
