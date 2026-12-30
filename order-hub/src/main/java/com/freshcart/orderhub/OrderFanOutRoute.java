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
            .recipientList(simple("direct:sms-${body[country]}"))
            .multicast().parallelProcessing()
                .to("direct:notify-warehouse", "direct:invoice")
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

        from("direct:sms-IN")
            .routeId("sms-in")
            .log("Text message for order ${body[id]} sent by the provider for India");

        from("direct:sms-US")
            .routeId("sms-us")
            .log("Text message for order ${body[id]} sent by the provider for the USA");

        from("direct:sms-DE")
            .routeId("sms-de")
            .log("Text message for order ${body[id]} sent by the provider for Germany");
    }
}
