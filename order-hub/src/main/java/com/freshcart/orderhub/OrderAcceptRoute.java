package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class OrderAcceptRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("direct:accept")
            .routeId("accept")
            .errorHandler(noErrorHandler())
            .bean(OrderValidator.class, "checkOrder")
            .setHeader("sku", simple("SHIP-${body.country}"))
            .enrich("direct:delivery-price", (order, answer) -> {
                Order body = order.getMessage().getBody(Order.class);
                Price price = answer.getMessage().getBody(Price.class);
                order.getMessage().setBody(body.withPrice(price == null ? null : price.price()));
                return order;
            })
            .removeHeader("sku")
            .to("direct:order-to-kafka");
    }
}
