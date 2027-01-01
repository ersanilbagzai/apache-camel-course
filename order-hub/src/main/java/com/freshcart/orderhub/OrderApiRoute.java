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
            .get("/{id}").outType(PricedOrder.class).to("direct:getOrder")
            .get("/{id}/total").outType(OrderTotal.class).to("direct:getTotal")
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
            .end()
            .setHeader("sku", simple("SHIP-${body.country}"))
            .enrich("direct:price", (order, price) -> {
                Order body = order.getMessage().getBody(Order.class);
                Price delivery = price.getMessage().getBody(Price.class);
                order.getMessage().setBody(new PricedOrder(body, delivery, null));
                return order;
            })
            .pollEnrich("file:{{orders.config}}?fileName=discount.txt&noop=true&idempotent=false", 2000, (order, file) -> {
                PricedOrder body = order.getMessage().getBody(PricedOrder.class);
                String discount = file == null ? "none" : file.getMessage().getBody(String.class).trim();
                order.getMessage().setBody(new PricedOrder(body.order(), body.delivery(), discount));
                return order;
            })
            .removeHeader("sku");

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

        from("direct:getTotal")
            .routeId("get-total")
            .bean(OrderStore.class, "find")
            .removeHeader("id")
            .filter(simple("${body} == null"))
                .setHeader(Exchange.HTTP_RESPONSE_CODE, constant(404))
                .setBody(constant(new ApiError("order not found")))
                .stop()
            .end()
            .setHeader("sku", simple("SHIP-${body.country}"))
            .enrich("direct:price", (order, price) -> {
                Order body = order.getMessage().getBody(Order.class);
                Price delivery = price.getMessage().getBody(Price.class);
                if (delivery == null) {
                    order.getMessage().setHeader(Exchange.HTTP_RESPONSE_CODE, 502);
                    order.getMessage().setBody(new ApiError("no delivery price"));
                } else {
                    order.getMessage().setBody(new OrderTotal(body.id(), body.amount() + delivery.price()));
                }
                return order;
            })
            .removeHeader("sku");
    }
}
