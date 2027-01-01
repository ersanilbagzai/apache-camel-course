package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.processor.aggregate.GroupedBodyAggregationStrategy;
import org.springframework.stereotype.Component;

@Component
public class OrderFanOutRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("direct:order-stored")
            .routeId("order-stored")
            .wireTap("direct:audit")
            .recipientList(simple("seda:sms-${body[country]}"))
            .multicast().parallelProcessing()
                .to("direct:notify-warehouse", "direct:invoice", "direct:country-batch")
            .end();

        from("direct:invoice")
            .routeId("invoice")
            .aggregate(simple("${body[customer]}"), new GroupedBodyAggregationStrategy())
                .completionSize(5)
                .completionTimeout(3000)
            .log("Invoice for ${exchangeProperty.CamelAggregatedCorrelationKey}: ${body.size()} orders, completed by ${exchangeProperty.CamelAggregatedCompletedBy}, written by ${threadName}");

        from("direct:audit")
            .routeId("audit")
            .marshal().json()
            .convertBodyTo(String.class)
            .to("jms:queue:orders.audit")
            .log("Audit copy of ${body} sent by ${threadName}");

        from("seda:sms-IN?concurrentConsumers=3")
            .routeId("sms-in")
            .process(exchange -> Thread.sleep(2000))
            .log("Text message for order ${body[id]} sent by the provider for India, on ${threadName}");

        from("seda:sms-US")
            .routeId("sms-us")
            .log("Text message for order ${body[id]} sent by the provider for the USA");

        from("seda:sms-DE")
            .routeId("sms-de")
            .log("Text message for order ${body[id]} sent by the provider for Germany");

        from("direct:country-batch")
            .routeId("country-batch")
            .aggregate(simple("${body[country]}"), new GroupedBodyAggregationStrategy())
                .completionInterval(10000)
            .log("Batch for ${exchangeProperty.CamelAggregatedCorrelationKey}: ${body.size()} orders")
            .setHeader("CamelFileName", simple("batch-${exchangeProperty.CamelAggregatedCorrelationKey}.txt"))
            .marshal().json()
            .convertBodyTo(String.class)
            .to("file:{{orders.batches}}?fileExist=Append&appendChars=\\n");
    }
}
