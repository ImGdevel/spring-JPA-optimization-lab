package com.study.base;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.study.base.service.BenchmarkService;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class StateAndLockScenariosTest {

    private static final ObjectMapper MAPPER = new ObjectMapper().enable(com.fasterxml.jackson.databind.SerializationFeature.INDENT_OUTPUT);

    @Nested
    @Testcontainers
    @SpringBootTest
    @TestPropertySource(properties = "spring.profiles.active=mysql")
    class MysqlProfile {

        @Container
        static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0")
                .withDatabaseName("testdb")
                .withUsername("testuser")
                .withPassword("1234");

        @Autowired
        BenchmarkService benchmarkService;

        @DynamicPropertySource
        static void mysqlProperties(DynamicPropertyRegistry registry) {
            registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
            registry.add("spring.datasource.username", MYSQL::getUsername);
            registry.add("spring.datasource.password", MYSQL::getPassword);
            registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
            registry.add("spring.flyway.locations", () -> "classpath:db/migration/common,classpath:db/migration/mysql");
        }

        @Test
        void lock_and_state_results_saved_mysql() throws Exception {
            Map<String, Object> results = new HashMap<>();
            results.put("optimistic", benchmarkService.benchmarkOptimisticLock());
            results.put("pessimistic", benchmarkService.benchmarkPessimisticLock());
            Path out = saveFunctionalResults("mysql", results);
            assertThat(Files.exists(out)).isTrue();
        }
    }

    @Nested
    @Testcontainers
    @SpringBootTest
    @TestPropertySource(properties = "spring.profiles.active=postgres")
    class PostgresProfile {

        @Container
        static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:15-alpine")
                .withDatabaseName("testdb")
                .withUsername("testuser")
                .withPassword("1234");

        @Autowired
        BenchmarkService benchmarkService;

        @DynamicPropertySource
        static void postgresProperties(DynamicPropertyRegistry registry) {
            registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
            registry.add("spring.datasource.username", POSTGRES::getUsername);
            registry.add("spring.datasource.password", POSTGRES::getPassword);
            registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
            registry.add("spring.flyway.locations", () -> "classpath:db/migration/common,classpath:db/migration/postgres");
        }

        @Test
        void lock_and_state_results_saved_postgres() throws Exception {
            Map<String, Object> results = new HashMap<>();
            results.put("optimistic", benchmarkService.benchmarkOptimisticLock());
            results.put("pessimistic", benchmarkService.benchmarkPessimisticLock());
            Path out = saveFunctionalResults("postgres", results);
            assertThat(Files.exists(out)).isTrue();
        }
    }

    private Path saveFunctionalResults(String profile, Map<String, Object> results) throws Exception {
        Path dir = Path.of("build", "reports", "db-comparison");
        Files.createDirectories(dir);
        Path file = dir.resolve("functional-" + profile + ".json");
        MAPPER.writeValue(file.toFile(), results);
        return file;
    }
}
