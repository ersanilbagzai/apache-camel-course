package com.freshcart.orderhub;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

@Component
public class OrderDbRoute extends RouteBuilder {

    @Override
    public void configure() {
        from("direct:save-order")
            .routeId("save-order")
            .errorHandler(noErrorHandler())
            .to("sql:insert into orders(id, customer, country, amount, price) values (:#${body.id}, :#${body.customer}, :#${body.country}, :#${body.amount}, :#${body.price})")
            .log("Order ${body.id} stored, rows: ${header.CamelSqlUpdateCount}");

        from("direct:find-order")
            .routeId("find-order")
            .to("sql:select id, customer, country, amount, price from orders where id = :#id?outputType=SelectOne")
            .bean(OrderRow.class, "toOrder");

        from("direct:orders-by-country")
            .routeId("orders-by-country")
            .to("sql:select id, customer, country, amount, price from orders where country = coalesce(:#${header.country}, country) order by id");

        from("sql:select id, customer, country, amount, price from orders where status = 'NEW'?onConsume=update orders set status = 'SENT' where id = :#id&delay=5000")
            .routeId("new-orders")
            .log("New order ${body[id]} found in the table: ${body}")
            .to("direct:order-stored");
    }
}
