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
            .to("direct:validate")
            .to("direct:save")
            .log("Back in new-order: ${body}");

        from("timer:phone?repeatCount=1&delay=3000")
            .routeId("phone-order")
            .setBody(constant("1 l milk"))
            .setHeader("customer", constant("C7"))
            .to("direct:validate")
            .to("direct:save");

        from("direct:validate")
            .routeId("validate")
            .bean(OrderService.class, "clean")
            .log("Validated: ${body}");

        from("direct:save")
            .routeId("save")
            .bean(OrderService.class, "audit")
            .log("Saved: ${body} for ${header.customer}");
    }
}
