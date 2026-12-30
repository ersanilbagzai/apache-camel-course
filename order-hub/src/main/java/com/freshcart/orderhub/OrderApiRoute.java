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

        onException(KafkaException.class)
            .handled(true)
            .setHeader(Exchange.HTTP_RESPONSE_CODE, constant(503))
            .setBody(constant(new ApiError("order service is busy, try again later")));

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
            .pollEnrich("file:{{orders.config}}?fileName=discount.txt&noop=true&idempotent=false", 2000, (order, file) -> {
                Order body = order.getMessage().getBody(Order.class);
                String discount = file == null ? "none" : file.getMessage().getBody(String.class).trim();
                order.getMessage().setBody(new PricedOrder(body, discount));
                return order;
            });

        from("direct:listOrders")
            .routeId("list-orders")
            .to("direct:orders-by-country");

        from("direct:newOrder")
            .routeId("new-order")
            .removeHeaders("*")
            .setVariable("order", body())
            .to("direct:accept")
            .setBody(exchange -> new OrderAccepted(exchange.getVariable("order", Order.class).id(), "accepted"))
            .setHeader(Exchange.HTTP_RESPONSE_CODE, constant(202))
            .log("Order ${variable.order.id} accepted");
    }
}
