package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.BindyType;
import org.springframework.stereotype.Component;

@Component
public class OrderImportRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("file:{{orders.in}}?include=orders-.*\\.csv&move=done&moveFailed=error&readLock=changed")
            .routeId("import-file")
            .log("Import of ${header.CamelFileName} starts")
            .unmarshal().bindy(BindyType.Csv, OrderLine.class, false)
            .split(body()).streaming()
                .to("direct:import-line")
            .end()
            .log("Import of ${header.CamelFileName} is done: ${body.size()} lines");

        from("direct:import-line")
            .routeId("import-line")
            .routeConfigurationId("orders")
            .bean(OrderValidator.class, "toOrder")
            .to("direct:accept");
    }
}
