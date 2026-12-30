package com.freshcart.orderhub;

import org.apache.camel.Exchange;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.model.rest.RestBindingMode;
import org.apache.kafka.common.KafkaException;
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

        onException(InvalidOrderException.class)
            .handled(true)
            .setHeader(Exchange.HTTP_RESPONSE_CODE, constant(400))
            .setBody(exchange -> new ApiError(
                exchange.getProperty(Exchange.EXCEPTION_CAUGHT, Exception.class).getMessage()));

        rest("/orders")
            .get("/{id}").outType(PricedOrder.class).to("direct:getOrder")
            .get().outType(Order[].class).to("direct:listOrders")
            .post().type(Order.class).outType(OrderAccepted.class).consumes("application/json").to("direct:newOrder");

        from("direct:getOrder")
            .routeId("get-order")
            .to("direct:find-order")
            .removeHeader("id")
            .filter(simple("${body} == null"))
                .setHeader(Exchange.HTTP_RESPONSE_CODE, constant(404))
                .setBody(constant(new ApiError("order not found")))
                .stop()
            .end()
            .setHeader("sku", simple("SHIP-${body.country}"))
            .enrich("direct:delivery-price", (order, price) -> {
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
            .to("direct:orders-by-country");

        from("direct:newOrder")
            .routeId("new-order")
            .bean(OrderValidator.class, "checkOrder")
            .removeHeaders("*")
            .setVariable("order", body())
            .doTry()
                .to("direct:order-to-kafka")
                .setBody(exchange -> new OrderAccepted(exchange.getVariable("order", Order.class).id(), "accepted"))
                .setHeader(Exchange.HTTP_RESPONSE_CODE, constant(202))
            .doCatch(KafkaException.class)
                .setBody(constant(new ApiError("order service is busy, try again later")))
                .setHeader(Exchange.HTTP_RESPONSE_CODE, constant(503))
            .doFinally()
                .log("Order ${variable.order.id} answered with ${header.CamelHttpResponseCode}")
            .end();
    }
}
