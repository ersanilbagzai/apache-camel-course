package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class HelloRoute extends RouteBuilder {

    @Value("${orders.period}")
    private long period;

    @Override
    public void configure() {
        log.info("orders.period from @Value: {}", period);

        from("timer:java?period={{orders.period}}&delay=5000")
            .routeId("hello-java")
            .setBody(constant("Hello from Java"))
            .log("${body}")
            .to("log:orders");

        from("timer:orders?period={{orders.check.period:5000}}")
            .routeId("order-check")
            .setBody(constant("Checking for new orders"))
            .log("${body}");

        from("timer:init?repeatCount=1")
            .routeId("startup-check")
            .setBody(constant("Order Hub started"))
            .log("${body} with a period of {{orders.period}} ms");
    }
}
