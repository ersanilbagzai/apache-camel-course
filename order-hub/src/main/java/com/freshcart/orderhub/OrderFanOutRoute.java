package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class OrderFanOutRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("direct:order-stored")
            .routeId("order-stored")
            .wireTap("direct:audit")
            .to("direct:notify-warehouse");

        from("direct:audit")
            .routeId("audit")
            .marshal().json()
            .convertBodyTo(String.class)
            .to("jms:queue:orders.audit");
    }
}
