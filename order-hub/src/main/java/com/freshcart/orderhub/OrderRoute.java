package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class OrderRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("file:{{orders.in}}?include=.*\\.csv&move=done&moveFailed=error&readLock=changed")
            .routeId("orders-in")
            .log("Got ${header.CamelFileName} with ${header.CamelFileLength} bytes")
            .to("file:{{orders.out}}?fileName=copy-${header.CamelFileName}")
            .setBody(simple("${header.CamelFileName}"))
            .to("file:{{orders.out}}?fileName=received.txt&fileExist=Append&appendChars=\\n");
    }
}
