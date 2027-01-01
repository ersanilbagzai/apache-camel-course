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
            .idempotentConsumer(header("CamelFileName")).idempotentRepository("importedFiles")
                .log("Import of ${header.CamelFileName} starts")
                .unmarshal().bindy(BindyType.Csv, OrderLine.class, false)
                .split(body())
                    .to("direct:check-order")
                .end()
                .log("Import of ${header.CamelFileName} is done: ${body.size()} lines")
            .end();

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
            .to("direct:save-order")
            .setVariable("order", body())
            .setHeader("CamelFileName", simple("order-${body.id}.json"))
            .marshal().json(JsonLibrary.Jackson, true)
            .toD("file:{{orders.out}}/${variable.order.country}")
            .filter(simple("${variable.order.amount} > {{orders.review-above}}"))
                .to("file:{{orders.out}}/review")
            .end();

        from("direct:write-error")
            .routeId("write-error")
            .setBody(simple("${header.CamelFileName} line ${header.line}: order ${body.orderId}: ${header.reason}"))
            .to("file:{{orders.errors}}?fileName=orders-errors.txt&fileExist=Append&appendChars=\\n");
    }
}
