package com.freshcart.orderhub;

import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.stereotype.Component;

@Component
public class PriceRoute extends RouteBuilder {

    @Override
    public void configure() {
        errorHandler(defaultErrorHandler()
            .maximumRedeliveries(3)
            .redeliveryDelay(1000)
            .useExponentialBackOff()
            .backOffMultiplier(2)
            .retryAttemptedLogLevel(LoggingLevel.WARN));

        rest("/prices")
            .get("/{sku}").outType(Price.class).to("direct:getPrice");

        from("direct:getPrice")
            .routeId("get-price")
            .to("direct:price");

        from("direct:price")
            .routeId("price")
            .setVariable("sku", header("sku"))
            .removeHeaders("*")
            .setHeader("CamelHttpMethod", constant("GET"))
            .log("Asking the price service for ${variable.sku}")
            .toD("http://{{price.host}}/prices/${variable.sku}")
            .log("Price service answered ${header.CamelHttpResponseCode} for ${variable.sku}")
            .unmarshal().json(JsonLibrary.Jackson, Price.class);
    }
}
