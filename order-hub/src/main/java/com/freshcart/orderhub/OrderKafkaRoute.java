package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.stereotype.Component;

@Component
public class OrderKafkaRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("direct:order-to-kafka")
            .routeId("order-to-kafka")
            .setHeader("CamelKafkaKey", simple("${body.customer}"))
            .marshal().json()
            .to("kafka:orders");

        from("kafka:orders?groupId=order-db&autoOffsetReset=earliest&allowManualCommit=true&autoCommitEnable=false")
            .routeId("order-from-kafka")
            .unmarshal().json(JsonLibrary.Jackson, Order.class)
            .log("Order ${body.id} of ${body.customer} read from partition ${header.CamelKafkaPartition}, offset ${header.CamelKafkaOffset}")
            .bean(OrderWork.class, "process")
            .log("Work on order ${body.id} is done")
            .bean(OffsetCommit.class, "commit");

        from("kafka:orders?groupId=order-audit&autoOffsetReset=earliest")
            .routeId("order-audit")
            .unmarshal().json(JsonLibrary.Jackson, Order.class)
            .setBody(simple("${body.id},${body.customer},${body.country},${body.amount}"))
            .to("file:{{orders.audit}}?fileName=orders-audit.txt&fileExist=Append&appendChars=\\n");
    }
}
