package com.greenfarm.stock;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class StockServiceRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("cxf:/stock?wsdlURL=wsdl/stock.wsdl&dataFormat=PAYLOAD")
            .routeId("stock-service")
            .convertBodyTo(String.class)
            .log("Question: ${body}")
            .unmarshal().jacksonXml(GetStock.class)
            .bean(StockList.class, "find");
    }
}
