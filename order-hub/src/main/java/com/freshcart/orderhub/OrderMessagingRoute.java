package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.stereotype.Component;

@Component
public class OrderMessagingRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("direct:publish-order")
            .routeId("publish-order")
            .removeHeaders("*")
            .marshal().json()
            .convertBodyTo(String.class)
            .to("jms:queue:orders.new?exchangePattern=InOnly")
            .to("jms:topic:orders.placed?exchangePattern=InOnly");

        from("jms:queue:orders.new?concurrentConsumers=3")
            .routeId("process-order")
            .to("jms:topic:orders.events")
            .unmarshal().json(JsonLibrary.Jackson, Order.class)
            .log("Order ${body.id} of ${body.customer} taken from the queue by ${threadName}");

        from("jms:topic:orders.events")
            .routeId("email-notice")
            .log("Email: order received ${body}");

        from("jms:topic:orders.events")
            .routeId("analytics")
            .log("Analytics: order counted ${body}");

        from("jms:topic:orders.placed")
            .routeId("sales-report")
            .log("Sales: new order ${body}");

        from("jms:topic:orders.placed")
            .routeId("india-desk")
            .unmarshal().json(JsonLibrary.Jackson, Order.class)
            .filter(simple("${body.country} == 'IN'"))
                .log("India desk: order ${body.id} of ${body.customer}")
            .end();
    }
}
