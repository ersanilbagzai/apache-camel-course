package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.component.jackson3.ListJacksonDataFormat;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.stereotype.Component;

@Component
public class JsonRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("file:{{orders.json}}?include=order-.*\\.json&move=done&moveFailed=error")
            .routeId("json-order")
            .unmarshal().json(JsonLibrary.Jackson, Order.class)
            .choice()
                .when(simple("${body.country} == 'IN'"))
                    .filter(simple("${body.amount} > 0"))
                        .to("direct:india")
                    .endChoice()
                .when(simple("${body.country} == 'US' && ${body.amount} > 1000"))
                    .to("direct:us-big")
                .otherwise()
                    .to("direct:other")
            .end()
            .log("Order ${body.id} is done");

        from("direct:india").routeId("india").log("India desk: ${body.customer}, ${body.amount}");
        from("direct:us-big").routeId("us-big").log("US desk, big order: ${body.customer}, ${body.amount}");
        from("direct:other").routeId("other").log("Other desk: ${body.customer}, ${body.amount}");

        from("file:{{orders.json}}?include=orders.*\\.json&move=done&moveFailed=error")
            .routeId("json-orders")
            .unmarshal(new ListJacksonDataFormat(Order.class))
            .log("${body.size()} orders, first customer: ${body[0].customer}")
            .marshal().json(JsonLibrary.Jackson, true)
            .to("file:{{orders.out}}/json");
    }
}
