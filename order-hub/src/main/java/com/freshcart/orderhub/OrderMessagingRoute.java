package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class OrderMessagingRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("direct:notify-warehouse")
            .routeId("notify-warehouse")
            .marshal().json()
            .convertBodyTo(String.class)
            .to("jms:queue:warehouse.notify")
            .log("Warehouse notified: ${body}");
    }
}
