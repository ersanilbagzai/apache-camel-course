package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class OrderRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("file:{{orders.in}}?include=.*\\.csv&move=done&moveFailed=error&readLock=changed")
            .routeId("orders-in")
            .convertBodyTo(String.class)
            .setHeader("country", simple("${header.CamelFileName.substring(0,2)}"))
            .bean(OrderService.class, "checkCountry").id("check-country")
            .log("Got ${header.CamelFileName} for country ${header.country}")
            .toD("file:{{orders.out}}/${header.country}")
            .setBody(simple("${header.CamelFileName}"))
            .to("file:{{orders.out}}?fileName=received.txt&fileExist=Append&appendChars=\\n");
    }
}
