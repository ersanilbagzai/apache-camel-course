package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.BindyType;
import org.springframework.stereotype.Component;

@Component
public class CsvRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("file:{{orders.csv}}?include=.*\\.csv&move=done&moveFailed=error")
            .routeId("csv-orders")
            .unmarshal().bindy(BindyType.Csv, OrderLine.class, false)
            .log("${body.size()} lines, first: ${body[0].customer} from ${body[0].country}, ${body[0].amount}")
            .marshal().jacksonXml(true)
            .to("file:{{orders.out}}/xml?fileName=${header.CamelFileName}.xml");
    }
}
