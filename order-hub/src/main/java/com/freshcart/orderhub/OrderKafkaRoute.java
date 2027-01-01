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
            .idempotentConsumer(simple("${body.id}")).idempotentRepository("orderIds")
                .to("direct:order-review")
                .to("direct:save-order")
            .end()
            .bean(OffsetCommit.class, "commit");

        from("direct:order-review")
            .routeId("order-review")
            .filter(simple("${body.amount} > {{orders.review-above}}"))
                .setVariable("order", body())
                .setHeader("CamelKafkaKey", simple("${body.customer}"))
                .marshal().json()
                .to("kafka:orders.review")
                .setBody(variable("order"))
                .log("Order ${body.id} is above {{orders.review-above}}, sent to orders.review")
            .end();
    }
}
