package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class OrderSftpRoute extends RouteBuilder {

    @Override
    public void configure() {
        String server = "sftp:{{sftp.host}}:{{sftp.port}}/orders";
        String login = "username={{sftp.user}}&password=RAW({{sftp.password}})&useUserKnownHostsFile=false";

        from(server + "?" + login + "&include=.*\\.csv&move=done&moveFailed=error&readLock=changed&delay=5000")
            .routeId("sftp-fetch")
            .log("Fetched ${header.CamelFileName} from the SFTP server")
            .to("file:{{orders.in}}")
            .setBody(simple("${header.CamelFileName} received at ${date:now:HH:mm:ss}"))
            .to("direct:sftp-receipt");

        from("direct:sftp-receipt")
            .routeId("sftp-receipt")
            .to(server + "/receipts?" + login + "&fileName=${file:name.noext}.txt&tempFileName=${file:name}.part")
            .log("Receipt ${header.CamelFileNameProduced} uploaded");
    }
}
