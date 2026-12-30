package com.freshcart.orderhub;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.apache.camel.EndpointInject;
import org.apache.camel.ProducerTemplate;
import org.apache.camel.component.mock.MockEndpoint;
import org.apache.camel.test.spring.junit6.CamelSpringBootTest;
import org.apache.camel.test.spring.junit6.MockEndpointsAndSkip;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@CamelSpringBootTest
@SpringBootTest(properties = "camel.main.java-routes-include-pattern=**/OrderApiRoute*")
@ActiveProfiles("test")
@MockEndpointsAndSkip("direct:order-to-kafka")
class NewOrderRouteTest {

    @Autowired
    ProducerTemplate template;

    @EndpointInject("mock:direct:order-to-kafka")
    MockEndpoint kafka;

    @BeforeEach
    void resetMock() {
        kafka.reset();
    }

    @Test
    void goodOrderGoesToKafka() throws Exception {
        Order order = new Order("2001", "Asha", "IN", 450.0);
        kafka.expectedMessageCount(1);
        kafka.expectedBodiesReceived(order);

        OrderAccepted answer = template.requestBody("direct:newOrder", order, OrderAccepted.class);

        assertEquals("accepted", answer.status());
        kafka.assertIsSatisfied();
    }

    @Test
    void orderWithoutCountryIsRefused() throws Exception {
        Order order = new Order("2002", "John", "", 80.0);
        kafka.expectedMessageCount(0);

        ApiError answer = template.requestBody("direct:newOrder", order, ApiError.class);

        assertEquals("country is missing", answer.error());
        kafka.assertIsSatisfied();
    }

    @Test
    void orderWithAmountZeroIsRefused() throws Exception {
        Order order = new Order("2003", "Ravi", "IN", 0);
        kafka.expectedMessageCount(0);

        ApiError answer = template.requestBody("direct:newOrder", order, ApiError.class);

        assertEquals("amount must be above zero", answer.error());
        kafka.assertIsSatisfied();
    }
}
