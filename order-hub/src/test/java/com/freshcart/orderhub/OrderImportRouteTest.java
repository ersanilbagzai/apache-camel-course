package com.freshcart.orderhub;

import org.apache.camel.EndpointInject;
import org.apache.camel.ProducerTemplate;
import org.apache.camel.component.mock.MockEndpoint;
import org.apache.camel.test.spring.junit6.CamelSpringBootTest;
import org.apache.camel.test.spring.junit6.MockEndpointsAndSkip;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@CamelSpringBootTest
@SpringBootTest(properties = {
        "camel.main.java-routes-include-pattern=**/OrderImportRoute*",
        "orders.in=target/test-orders/in"})
@ActiveProfiles("test")
@MockEndpointsAndSkip("direct:write-*")
class OrderImportRouteTest {

    @Autowired
    ProducerTemplate template;

    @EndpointInject("mock:direct:write-order")
    MockEndpoint good;

    @EndpointInject("mock:direct:write-error")
    MockEndpoint bad;

    @Test
    void badAmountGoesToTheErrors() throws Exception {
        String csv = "orderId,customer,country,amount\n"
                + "3001,Asha,IN,450.00\n"
                + "3002,John,US,abc\n"
                + "3003,Ravi,IN,80.00\n";
        good.expectedMessageCount(2);
        bad.expectedMessageCount(1);
        bad.expectedHeaderReceived("reason", "amount is not a number");

        template.sendBodyAndHeader("file:{{orders.in}}", csv, "CamelFileName", "orders-test.csv");

        good.assertIsSatisfied();
        bad.assertIsSatisfied();
    }
}
