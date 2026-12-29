package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class OrderRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("timer:order?repeatCount=1")
            .routeId("new-order")
            .setBody(constant("2 kg apples"))
            .setHeader("customer", constant("C42"))
            .setProperty("source", constant("timer"))
            .log("${body} for ${header.customer} from ${exchangeProperty.source}")
            .setVariable("original", simple("${body}"))
            .setBody(constant("Order received"))
            .log("Body now: ${body}")
            .setBody(simple("${variable.original}"))
            .log("Body again: ${body}")
            .to("log:exchange?showAll=true&multiline=true")
            .removeHeaders("*")
            .log("Headers left: ${headers}");
    }
}
