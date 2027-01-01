package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.BindyType;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.stereotype.Component;

@Component
public class CustomerRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("file:{{customers.in}}?include=.*\\.csv&move=done&moveFailed=error")
            .routeId("customers-in")
            .unmarshal().bindy(BindyType.Csv, CustomerLine.class, false)
            .log("${body.size()} customers, first: ${body[0].name}")
            .marshal().json(JsonLibrary.Jackson, true)
            .to("file:{{orders.out}}/customers?fileName=${date:now:yyyy-MM-dd}/customers-${date:now:HHmmss}.json");
    }
}
