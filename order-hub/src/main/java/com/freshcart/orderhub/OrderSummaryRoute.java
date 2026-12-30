package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.apache.camel.processor.aggregate.GroupedBodyAggregationStrategy;
import org.springframework.stereotype.Component;

@Component
public class OrderSummaryRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("kafka:orders?groupId=order-summary&autoOffsetReset=earliest")
            .routeId("summary-from-kafka")
            .routeConfigurationId("orders")
            .unmarshal().json(JsonLibrary.Jackson, Order.class)
            .idempotentConsumer(simple("${body.id}")).idempotentRepository("summaryIds")
                .to("direct:summary")
            .end();

        from("direct:summary")
            .routeId("summary")
            .aggregate(simple("${body.country}"), new GroupedBodyAggregationStrategy())
                .completionInterval("{{orders.summary-interval}}")
                .forceCompletionOnStop()
            .bean(OrderSummary.class, "toCsv")
            .to("file:{{orders.summary}}?fileName=${exchangeProperty.CamelAggregatedCorrelationKey}-${date:now:yyyyMMdd-HHmmss}.csv")
            .log("Summary file ${header.CamelFileNameProduced} written");
    }
}
