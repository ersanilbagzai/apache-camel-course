package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class HeartbeatRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("timer:heartbeat?period={{heartbeat.period}}")
            .routeId("heartbeat")
            .log("Heartbeat every {{heartbeat.period}} ms");
    }
}
