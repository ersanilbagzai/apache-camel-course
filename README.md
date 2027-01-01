# Apache Camel 4 for Beginners with Spring Boot

Course files. Every lecture with code has two tags, so you can start from exactly where the lecture starts and compare with its result.

| Tag | What it holds |
|---|---|
| `s08-02-start` | the code at the start of lecture 8.2 |
| `s08-02-end` | the code at the end of lecture 8.2 |
| `s08-06-solution` | the solution of the exercise in quiz 8.6 |
| `sb-01-start`, `sb-01-end` | the bonus lectures |

```
git clone https://github.com/ersanilbagzai/apache-camel-course.git
cd apache-camel-course
git checkout s08-02-start
```

## Folders

| Folder | What it is |
|---|---|
| `first-route` | the first routes, run with the Camel CLI |
| `order-hub` | the Spring Boot project of the course |
| `price-service` | the small service that gives prices, on port 8081 |
| `lab` | the Docker Compose file with Kafka, Artemis, PostgreSQL and SFTP |

A folder appears at the lecture that first needs it.

## Versions

Apache Camel 4.22.3 LTS, Java 21, Spring Boot 4.1.3. The project brings its own Maven wrapper.

The users and passwords in `lab` are for your own machine only. Never use them on a real server.
