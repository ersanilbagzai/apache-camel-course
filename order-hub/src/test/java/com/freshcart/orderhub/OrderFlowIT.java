package com.freshcart.orderhub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.InetSocketAddress;
import java.util.concurrent.TimeUnit;

import com.sun.net.httpserver.HttpServer;

import org.apache.camel.CamelContext;
import org.apache.camel.ProducerTemplate;
import org.apache.camel.builder.NotifyBuilder;
import org.apache.camel.test.spring.junit6.CamelSpringBootTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@CamelSpringBootTest
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT,
        properties = "camel.main.java-routes-exclude-pattern=**/OrderSftpRoute*")
@DirtiesContext
class OrderFlowIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.7");

    @Container
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.4.0");

    @Container
    static GenericContainer<?> artemis = new GenericContainer<>("apache/artemis:2.58.0")
            .withEnv("ARTEMIS_USER", "freshcart")
            .withEnv("ARTEMIS_PASSWORD", "freshcart")
            .withExposedPorts(61616);

    @DynamicPropertySource
    static void addresses(DynamicPropertyRegistry registry) throws Exception {
        HttpServer prices = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        prices.createContext("/prices/SHIP-IN", call -> {
            byte[] json = "{\"sku\":\"SHIP-IN\",\"price\":40.0}".getBytes();
            call.sendResponseHeaders(200, json.length);
            call.getResponseBody().write(json);
            call.close();
        });
        prices.start();
        registry.add("price.host", () -> "localhost:" + prices.getAddress().getPort());
        registry.add("camel.component.kafka.brokers", kafka::getBootstrapServers);
        registry.add("spring.artemis.broker-url", () -> "tcp://localhost:" + artemis.getMappedPort(61616));
    }

    @LocalServerPort
    int port;

    @Autowired
    CamelContext camelContext;

    @Autowired
    ProducerTemplate template;

    @Autowired
    JdbcTemplate jdbc;

    String post(String id) {
        String order = "{\"id\":\"" + id + "\",\"customer\":\"Asha\",\"country\":\"IN\",\"amount\":450.0}";
        return template.requestBodyAndHeader("http://localhost:" + port + "/api/orders", order,
                "Content-Type", "application/json", String.class);
    }

    int rows(String id) {
        return jdbc.queryForObject("select count(*) from orders where id = ?", Integer.class, id);
    }

    double price(String id) {
        return jdbc.queryForObject("select price from orders where id = ?", Double.class, id);
    }

    @Test
    void orderReachesTheDatabaseAndTheWarehouse() {
        NotifyBuilder stored = new NotifyBuilder(camelContext)
                .fromRoute("order-from-kafka").whenCompleted(1).create();
        NotifyBuilder notified = new NotifyBuilder(camelContext)
                .wereSentTo("jms:queue:warehouse.notify").whenCompleted(1).create();

        String answer = post("2001");

        assertEquals("{\"id\":\"2001\",\"status\":\"accepted\"}", answer);
        assertTrue(stored.matches(20, TimeUnit.SECONDS));
        assertEquals(1, rows("2001"));
        assertEquals(40.0, price("2001"));
        assertTrue(notified.matches(20, TimeUnit.SECONDS));
    }

    @Test
    void sameOrderTwiceGivesOneRow() {
        NotifyBuilder both = new NotifyBuilder(camelContext)
                .fromRoute("order-from-kafka").whenCompleted(2).create();

        post("2002");
        post("2002");

        assertTrue(both.matches(20, TimeUnit.SECONDS));
        assertEquals(1, rows("2002"));
    }
}
