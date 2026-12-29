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
            .log("Order ${body.id} of ${body.customer} from ${body.country}: ${body.amount}")
            .marshal().json(JsonLibrary.Jackson, true)
            .to("file:{{orders.out}}/json");

        from("file:{{orders.json}}?include=orders.*\\.json&move=done&moveFailed=error")
            .routeId("json-orders")
            .unmarshal(new ListJacksonDataFormat(Order.class))
            .log("${body.size()} orders, first customer: ${body[0].customer}")
            .marshal().json(JsonLibrary.Jackson, true)
            .to("file:{{orders.out}}/json");
    }
}
