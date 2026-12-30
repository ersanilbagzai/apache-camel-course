package com.freshcart.orderhub;

import org.apache.camel.ExchangePattern;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.stereotype.Component;

@Component
public class StockRoute extends RouteBuilder {

    @Override
    public void configure() {
        rest("/stock")
            .get("/{sku}").outType(Stock.class).to("direct:getStock");

        from("direct:getStock")
            .routeId("get-stock")
            .setBody(header("sku"))
            .removeHeaders("*")
            .to(ExchangePattern.InOut, "jms:queue:stock.request?requestTimeout=5000")
            .removeHeaders("JMS*")
            .unmarshal().json(JsonLibrary.Jackson, Stock.class);

        from("jms:queue:stock.request")
            .routeId("stock-reply")
            .log("The warehouse got a question about ${body}, correlation ID ${header.JMSCorrelationID}")
            .setBody(simple("{\"sku\":\"${body}\",\"inStock\":25}"));
    }
}
