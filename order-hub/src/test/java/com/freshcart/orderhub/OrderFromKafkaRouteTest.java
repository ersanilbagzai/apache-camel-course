package com.freshcart.orderhub;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import java.util.concurrent.atomic.AtomicInteger;

import org.apache.camel.CamelContext;
import org.apache.camel.EndpointInject;
import org.apache.camel.ProducerTemplate;
import org.apache.camel.builder.AdviceWith;
import org.apache.camel.component.kafka.consumer.KafkaManualCommit;
import org.apache.camel.component.mock.MockEndpoint;
import org.apache.camel.test.spring.junit6.CamelSpringBootTest;
import org.apache.camel.test.spring.junit6.UseAdviceWith;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.annotation.DirtiesContext.ClassMode;
import org.springframework.test.context.ActiveProfiles;

@CamelSpringBootTest
@SpringBootTest(properties = "camel.main.java-routes-include-pattern=**/OrderKafkaRoute*,**/OrderDeadRoute*,**/ErrorConfig*")
@ActiveProfiles("test")
@UseAdviceWith
@DirtiesContext(classMode = ClassMode.AFTER_EACH_TEST_METHOD)
class OrderFromKafkaRouteTest {

    static final String ORDER = "{\"id\":\"2001\",\"customer\":\"Asha\",\"country\":\"IN\",\"amount\":450.0}";

    @Autowired
    CamelContext camelContext;

    @Autowired
    ProducerTemplate template;

    @EndpointInject("mock:db")
    MockEndpoint db;

    @EndpointInject("mock:dead")
    MockEndpoint dead;

    AtomicInteger commits = new AtomicInteger();

    @BeforeEach
    void changeTheRoutes() throws Exception {
        AdviceWith.adviceWith(camelContext, "order-from-kafka", a -> {
            a.replaceFromWith("direct:start");
            a.weaveByToUri("direct:save-order").replace().to("mock:db");
        });
        AdviceWith.adviceWith(camelContext, "order-dead", a -> a.weaveByToUri("jms:*").replace().to("mock:dead"));
        AdviceWith.adviceWith(camelContext, "order-to-kafka", a -> a.weaveByToUri("kafka:*").replace().to("mock:kafka"));
        camelContext.start();
    }

    void send() {
        KafkaManualCommit commit = () -> commits.incrementAndGet();
        template.sendBodyAndHeader("direct:start", ORDER, "CamelKafkaManualCommit", commit);
    }

    @Test
    void goodOrderIsStored() throws Exception {
        db.expectedMessageCount(1);
        dead.expectedMessageCount(0);

        send();

        db.assertIsSatisfied();
        dead.assertIsSatisfied();
        assertEquals(1, commits.get());
    }

    @Test
    void sameOrderTwiceIsStoredOnce() throws Exception {
        db.expectedMessageCount(1);

        send();
        send();

        db.assertIsSatisfied();
        assertEquals(2, commits.get());
    }

    @Test
    void refusedOrderIsParkedWithItsReason() throws Exception {
        db.whenAnyExchangeReceived(exchange -> {
            throw new SQLException("value too long");
        });
        db.expectedMessageCount(4);
        dead.expectedBodiesReceived(ORDER);
        dead.expectedHeaderReceived("reason", "value too long");

        send();

        db.assertIsSatisfied();
        dead.assertIsSatisfied();
        assertEquals(1, commits.get());
    }

    @Test
    void databaseDownIsRetriedUntilItIsBack() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        db.whenAnyExchangeReceived(exchange -> {
            if (calls.incrementAndGet() <= 4) {
                throw new SQLTransientConnectionException("the database is down");
            }
        });
        db.expectedMessageCount(5);
        dead.expectedMessageCount(0);

        send();

        db.assertIsSatisfied();
        dead.assertIsSatisfied();
        assertEquals(1, commits.get());
    }
}
