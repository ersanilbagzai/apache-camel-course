package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.BindyType;
import org.springframework.stereotype.Component;

@Component
public class CsvRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("file:{{orders.csv}}?include=.*\\.csv&move=done&moveFailed=error")
            .routeId("csv-orders")
            .unmarshal().bindy(BindyType.Csv, OrderLine.class, false)
            .setVariable("file", simple("${header.CamelFileName}"))
            .split(body())
                .setHeader("country", simple("${body.country}"))
                .log("Line ${exchangeProperty.CamelSplitIndex} of ${exchangeProperty.CamelSplitSize}, last: ${exchangeProperty.CamelSplitComplete}: ${body.customer} from ${header.country} (${variable.file})")
            .end()
            .log("After the split: ${body.size()} lines, country: '${header.country}'");

        from("file:{{orders.csv}}/lines?move=done&moveFailed=error")
            .routeId("csv-lines")
            .split(body().tokenize("\n")).streaming()
                .filter(simple("${exchangeProperty.CamelSplitIndex} > 0"))
                    .log("Line ${exchangeProperty.CamelSplitIndex}: ${body}")
                .end()
            .end();
    }
}
