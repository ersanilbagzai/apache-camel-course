package com.freshcart.orderhub;

import java.io.IOException;

import org.apache.camel.Exchange;
import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.http.base.HttpOperationFailedException;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.stereotype.Component;

@Component
public class PriceRoute extends RouteBuilder {

    @Override
    public void configure() {
        onException(HttpOperationFailedException.class, IOException.class)
            .maximumRedeliveries(3)
            .redeliveryDelay(500)
            .retryAttemptedLogLevel(LoggingLevel.WARN)
            .handled(true)
            .setHeader(Exchange.HTTP_RESPONSE_CODE, constant(502))
            .setBody(constant(new ApiError("price service not available")));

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
            .throttle(5)
            .log("Asking the price service for ${variable.sku}")
            .toD("http://{{price.host}}/prices/${variable.sku}")
            .log("Price service answered ${header.CamelHttpResponseCode} for ${variable.sku}")
            .unmarshal().json(JsonLibrary.Jackson, Price.class);

        from("direct:delivery-price")
            .routeId("delivery-price")
            .setVariable("sku", header("sku"))
            .removeHeaders("*")
            .setHeader("CamelHttpMethod", constant("GET"))
            .circuitBreaker()
                .resilience4jConfiguration()
                    .slidingWindowSize(4)
                    .minimumNumberOfCalls(4)
                    .waitDurationInOpenState("10s")
                    .permittedNumberOfCallsInHalfOpenState(2)
                .end()
                .log("Asking the price service for ${variable.sku}")
                .toD("http://{{price.host}}/prices/${variable.sku}")
                .unmarshal().json(JsonLibrary.Jackson, Price.class)
                .log("Delivery price for ${variable.sku}: ${body.price}")
            .onFallback()
                .log("No delivery price for ${variable.sku}: fallback")
                .setBody(constant(null))
            .end()
            .log("The circuit breaker is ${exchangeProperty.CamelCircuitBreakerState}");
    }
}
