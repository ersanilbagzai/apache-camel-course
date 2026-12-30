package com.freshcart.orderhub;

import java.sql.SQLTransientConnectionException;

import org.apache.camel.Exchange;
import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteConfigurationBuilder;
import org.apache.camel.model.RouteConfigurationDefinition;
import org.apache.kafka.common.KafkaException;
import org.springframework.stereotype.Component;

@Component
public class ErrorConfig extends RouteConfigurationBuilder {

    @Override
    public void configuration() {
        // every route that does not choose a name: three retries, then the log
        routeConfiguration()
            .errorHandler(defaultErrorHandler()
                .maximumRedeliveries(3)
                .redeliveryDelay(1000)
                .useExponentialBackOff()
                .backOffMultiplier(2)
                .retryAttemptedLogLevel(LoggingLevel.WARN));

        // "api": somebody waits for an answer
        RouteConfigurationDefinition api = routeConfiguration("api");
        api.onException(InvalidOrderException.class)
            .handled(true)
            .setHeader(Exchange.HTTP_RESPONSE_CODE, constant(400))
            .setBody(exchange -> new ApiError(
                exchange.getProperty(Exchange.EXCEPTION_CAUGHT, Exception.class).getMessage()));
        api.onException(KafkaException.class)
            .handled(true)
            .setHeader(Exchange.HTTP_RESPONSE_CODE, constant(503))
            .setBody(constant(new ApiError("order service is busy, try again later")));
        api.onException(PriceServiceException.class)
            .maximumRedeliveries(3)
            .redeliveryDelay(500)
            .useExponentialBackOff()
            .backOffMultiplier(2)
            .retryAttemptedLogLevel(LoggingLevel.WARN)
            .handled(true)
            .setBody(variable("order"))
            .to("direct:order-dead")
            .setHeader(Exchange.HTTP_RESPONSE_CODE, constant(202))
            .setBody(exchange -> new OrderAccepted(exchange.getVariable("order", Order.class).id(), "parked"));

        // "orders": nobody waits, so an order that fails is parked in orders.dead
        RouteConfigurationDefinition orders = routeConfiguration("orders");
        orders.errorHandler(deadLetterChannel("direct:order-dead")
            .maximumRedeliveries(3)
            .redeliveryDelay(1000)
            .useExponentialBackOff()
            .backOffMultiplier(2)
            .retryAttemptedLogLevel(LoggingLevel.WARN)
            .useOriginalMessage());
        orders.onException(InvalidOrderException.class)
            .maximumRedeliveries(0);
        orders.onException(SQLTransientConnectionException.class)
            .maximumRedeliveries(-1)
            .maximumRedeliveryDelay(5000)
            .retryAttemptedLogLevel(LoggingLevel.WARN);
    }
}
