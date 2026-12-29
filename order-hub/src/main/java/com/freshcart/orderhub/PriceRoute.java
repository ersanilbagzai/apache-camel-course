package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.dataformat.JsonLibrary;
import org.springframework.stereotype.Component;

@Component
public class PriceRoute extends RouteBuilder {

    @Override
    public void configure() {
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
            .toD("http://{{price.host}}/prices/${variable.sku}?throwExceptionOnFailure=false")
            .log("Price service answered ${header.CamelHttpResponseCode} for ${variable.sku}")
            .choice()
                .when(simple("${header.CamelHttpResponseCode} == 200"))
                    .unmarshal().json(JsonLibrary.Jackson, Price.class)
                .endChoice()
                .otherwise()
                    .setBody(constant(new ApiError("no price available")))
            .end();
    }
}
