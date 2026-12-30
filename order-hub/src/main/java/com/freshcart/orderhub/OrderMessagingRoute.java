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
            .to("jms:queue:orders.new?exchangePattern=InOnly");

        from("direct:notify-warehouse")
            .routeId("notify-warehouse")
            .marshal().json()
            .convertBodyTo(String.class)
            .to("jms:queue:warehouse.notify")
            .log("Warehouse notified: ${body}");

        from("jms:queue:orders.new?concurrentConsumers=3&transacted=true")
            .routeId("process-order")
            .errorHandler(noErrorHandler())
            .log("Delivery ${header.JMSXDeliveryCount} of the message: ${body}")
            .to("jms:topic:orders.events")
            .unmarshal().json(JsonLibrary.Jackson, Order.class)
            .log("Order ${body.id} of ${body.customer} taken from the queue by ${threadName}");

        from("jms:topic:orders.events")
            .routeId("email-notice")
            .log("Email: order received ${body}");

        from("jms:topic:orders.events")
            .routeId("analytics")
            .log("Analytics: order counted ${body}");
    }
}
