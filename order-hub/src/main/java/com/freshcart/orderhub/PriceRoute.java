package com.freshcart.orderhub;

import org.apache.camel.Exchange;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.stereotype.Component;

@Component
public class PriceRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("direct:delivery-price")
            .routeId("delivery-price")
            .errorHandler(noErrorHandler())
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
                .toD("http://{{price.host}}/prices/${variable.sku}?okStatusCodeRange=200-299,404")
            .onFallback()
                .throwException(PriceServiceException.class, "price service not available")
            .end()
            .filter(header(Exchange.HTTP_RESPONSE_CODE).isEqualTo(404))
                .throwException(InvalidOrderException.class, "no price for ${variable.sku}")
            .end()
            .unmarshal().json(JsonLibrary.Jackson, Price.class);
    }
}
