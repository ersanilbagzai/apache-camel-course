package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.BindyType;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.stereotype.Component;

@Component
public class OrderImportRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("file:{{orders.in}}?include=orders-.*\\.csv&move=done&moveFailed=error&readLock=changed")
            .routeId("import-file")
            .log("Import of ${header.CamelFileName} starts")
            .unmarshal().bindy(BindyType.Csv, OrderLine.class, false)
            .split(body())
                .to("direct:check-order")
            .end()
            .log("Import of ${header.CamelFileName} is done: ${body.size()} lines");

        from("direct:check-order")
            .routeId("check-order")
            .bean(OrderValidator.class, "check")
            .choice()
                .when(simple("${header.valid} == true"))
                    .to("direct:write-order")
                .otherwise()
                    .to("direct:write-error")
            .end();

        from("direct:write-order")
            .routeId("write-order")
            .bean(OrderValidator.class, "toOrder")
            .setVariable("order", body())
            .choice()
                .when(simple("${body.country} == 'US'"))
                    .to("direct:to-xml")
                .otherwise()
                    .to("direct:to-json")
            .end()
            .toD("file:{{orders.out}}/${variable.order.country}")
            .filter(simple("${variable.order.amount} > {{orders.review-above}}"))
                .to("file:{{orders.out}}/review")
            .end();

        from("direct:to-xml")
            .routeId("to-xml")
            .setHeader("CamelFileName", simple("order-${body.id}.xml"))
            .marshal().jacksonXml(true);

        from("direct:to-json")
            .routeId("to-json")
            .setHeader("CamelFileName", simple("order-${body.id}.json"))
            .marshal().json(JsonLibrary.Jackson, true);

        from("direct:write-error")
            .routeId("write-error")
            .setBody(simple("${header.CamelFileName} line ${header.line}: order ${body.orderId}: ${header.reason}"))
            .to("file:{{orders.errors}}?fileName=orders-errors.txt&fileExist=Append&appendChars=\\n");
    }
}
