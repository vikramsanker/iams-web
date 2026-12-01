package com.iams.db;

import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Runs against PostgreSQL in Docker; skipped when Docker isn't available. */
@Testcontainers(disabledWithoutDocker = true)
class PostgresTest extends AbstractDatabaseTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:16-alpine");
}
