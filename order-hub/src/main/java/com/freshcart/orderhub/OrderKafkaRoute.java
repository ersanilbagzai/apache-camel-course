package com.freshcart.orderhub;

import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.stereotype.Component;

@Component
public class OrderKafkaRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("direct:order-to-kafka")
            .routeId("order-to-kafka")
            .errorHandler(noErrorHandler())
            .setHeader("CamelKafkaKey", simple("${body.customer}"))
            .marshal().json()
            .to("kafka:orders");

        from("kafka:orders?groupId=order-db&autoOffsetReset=earliest&allowManualCommit=true&autoCommitEnable=false")
            .routeId("order-from-kafka")
            .errorHandler(deadLetterChannel("direct:order-dead")
                .maximumRedeliveries(3)
                .redeliveryDelay(1000)
                .retryAttemptedLogLevel(LoggingLevel.WARN)
                .useOriginalMessage())
            .wireTap("direct:received-copy")
            .unmarshal().json(JsonLibrary.Jackson, Order.class)
            .log("Order ${body.id} of ${body.customer} read from partition ${header.CamelKafkaPartition}, offset ${header.CamelKafkaOffset}")
            .idempotentConsumer(simple("${body.id}")).idempotentRepository("orderIds")
                .to("direct:save-order")
            .end()
            .bean(OffsetCommit.class, "commit");

        from("direct:order-dead")
            .routeId("order-dead")
            .setHeader("reason", simple("${exception.message}"))
            .to("kafka:orders.errors")
            .bean(OffsetCommit.class, "commit")
            .log("Record parked in the topic orders.errors: ${header.reason}");

        from("direct:received-copy")
            .routeId("received-copy")
            .to("jms:queue:orders.received")
            .log("Copy of a received order: ${body}");
    }
}
