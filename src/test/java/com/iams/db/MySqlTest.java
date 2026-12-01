package com.iams.db;

import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Runs against MySQL in Docker; skipped when Docker isn't available. */
@Testcontainers(disabledWithoutDocker = true)
class MySqlTest extends AbstractDatabaseTest {

    @Container
    @ServiceConnection
    static MySQLContainer<?> db = new MySQLContainer<>("mysql:8.4");
}
