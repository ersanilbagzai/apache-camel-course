# FreshCart Order Hub

The final project of the course "Apache Camel 4 for Beginners with Spring Boot".
Camel 4.22.3, Spring Boot 4.1.3, Java 21.

## The picture

```
web site  -- POST /api/orders --+
                                +--> accept --> Kafka topic orders --+--> PostgreSQL, one row per order --> JMS queue warehouse.notify
partner   -- CSV file on SFTP --+      |                             |
                                       |                             +--> one summary file per country, every minute
                                price service

an order that cannot go on  -->  JMS queue orders.dead, with the header reason
```

| Step | Class |
|---|---|
| intake from the REST API | `OrderApiRoute` |
| intake from SFTP, one message per line | `OrderSftpRoute`, `OrderImportRoute` |
| validate, add the price, send to Kafka | `OrderAcceptRoute`, `OrderValidator`, `PriceRoute` |
| store each order once | `OrderKafkaRoute`, `OrderDbRoute`, `OrderIdsConfig` |
| tell the warehouse | `OrderFanOutRoute`, `OrderMessagingRoute` |
| summary per country | `OrderSummaryRoute`, `OrderSummary` |
| all error rules | `ErrorConfig`, `OrderDeadRoute` |

## Run it

1. The lab, in the folder `lab`: `docker compose up -d`
2. The topic, in the folder `lab`:
   `docker compose exec kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:9092 --create --topic orders --partitions 3`
3. The price service, in the folder `price-service`: `camel run price-service.yaml --port 8081`
4. The application, in the folder `order-hub`, in one of two ways:
   - from the source: `./mvnw spring-boot:run`
   - as a container: `./mvnw package`, then `docker build -t freshcart/order-hub:1.0.0 .`, then `docker compose up -d --wait`

Try it, in the folder `order-hub`:

- `curl -i -X POST localhost:8080/api/orders -H "Content-Type: application/json" -d @samples/order-2001.json`
- `cp samples/orders-2027-01-04.csv ../lab/sftp-data/orders/`

Look at the results: the table `orders` in PostgreSQL, the queues in the Artemis console (http://localhost:8161),
the files in `orders/summary`, the health page http://localhost:9876/observe/health/ready.

The profile `dev` writes the summary files every 10 seconds, not every minute.

## Break it

| Do this | Expect this |
|---|---|
| post `samples/order-2004.json` (amount 0) | 400 with a JSON error, nothing is stored |
| upload `samples/orders-2026-12-31.csv` (two bad lines) | three rows, two messages in `orders.dead` with the reason |
| send the same order or the same file again | no second row, no second message to the warehouse |
| stop the price service, post an order | three retries, then `"status":"parked"`; the order is in `orders.dead` |
| stop PostgreSQL, post an order, start PostgreSQL | 202 at once; the order is stored when the database is back |
| stop Kafka, post an order | 503, the caller keeps the order; readiness is 503 until Kafka is back |

## Test it

- `./mvnw test`: the fast tests, no lab needed
- `./mvnw verify`: also the integration test; it starts its own Kafka, PostgreSQL and Artemis with Docker
