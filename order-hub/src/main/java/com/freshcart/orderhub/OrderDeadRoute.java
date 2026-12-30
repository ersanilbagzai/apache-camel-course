package com.freshcart.orderhub;

import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class OrderDeadRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("direct:order-dead")
            .routeId("order-dead")
            .setHeader("reason", simple("${exception.message}"))
            .setHeader("file", header("CamelFileName"))
            .filter(body().not().isInstanceOf(String.class))
                .marshal().json()
                .convertBodyTo(String.class)
            .end()
            .to("jms:queue:orders.dead?exchangePattern=InOnly")
            .bean(OffsetCommit.class, "commit")
            .log(LoggingLevel.WARN, "Order parked in orders.dead: ${header.reason}");
    }
}
