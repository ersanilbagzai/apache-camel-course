package com.freshcart.orderhub;

import org.apache.camel.Exchange;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.rest.RestBindingMode;
import org.springframework.stereotype.Component;

@Component
public class OrderApiRoute extends RouteBuilder {

    @Override
    public void configure() {
        restConfiguration()
            .contextPath("/api")
            .bindingMode(RestBindingMode.json)
            .clientRequestValidation(true)
            .apiContextPath("/api-doc")
            .apiProperty("api.title", "FreshCart Order API")
            .apiProperty("api.version", "1.0.0");

        rest("/orders")
            .get("/{id}").outType(Order.class).to("direct:getOrder")
            .get().outType(Order[].class).to("direct:listOrders")
            .post().type(Order.class).consumes("application/json").to("direct:newOrder");

        from("direct:getOrder")
            .routeId("get-order")
            .bean(OrderStore.class, "find")
            .removeHeader("id")
            .filter(simple("${body} == null"))
                .setHeader(Exchange.HTTP_RESPONSE_CODE, constant(404))
                .setBody(constant(new ApiError("order not found")))
                .stop()
            .end();

        from("direct:listOrders")
            .routeId("list-orders")
            .bean(OrderStore.class, "byCountry");

        from("direct:newOrder")
            .routeId("new-order")
            .bean(OrderValidator.class, "checkOrder")
            .filter(simple("${header.valid} == false"))
                .setHeader(Exchange.HTTP_RESPONSE_CODE, constant(400))
                .bean(OrderValidator.class, "toError")
                .removeHeaders("valid|reason")
                .stop()
            .end()
            .removeHeaders("valid|reason")
            .bean(OrderStore.class, "save")
            .setHeader(Exchange.HTTP_RESPONSE_CODE, constant(201));
    }
}
