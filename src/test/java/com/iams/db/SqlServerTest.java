package com.iams.db;

import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.MSSQLServerContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Runs against SQL Server in Docker. The SQL Server image is large and doesn't run natively on
 * Apple Silicon, so this only runs when IAMS_TEST_SQLSERVER=true.
 */
@Testcontainers(disabledWithoutDocker = true)
@EnabledIfEnvironmentVariable(named = "IAMS_TEST_SQLSERVER", matches = "true")
class SqlServerTest extends AbstractDatabaseTest {

    @Container
    @ServiceConnection
    static MSSQLServerContainer<?> db = new MSSQLServerContainer<>("mcr.microsoft.com/mssql/server:2022-latest").acceptLicense();
}
