package com.freshcart.orderhub;

import javax.sql.DataSource;

import org.apache.camel.processor.idempotent.jdbc.JdbcMessageIdRepository;
import org.apache.camel.spi.IdempotentRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OrderIdsConfig {

    @Bean
    public IdempotentRepository orderIds(DataSource dataSource) {
        return new JdbcMessageIdRepository(dataSource, "order-db");
    }

    @Bean
    public IdempotentRepository importedFiles(DataSource dataSource) {
        return new JdbcMessageIdRepository(dataSource, "import-file");
    }
}
