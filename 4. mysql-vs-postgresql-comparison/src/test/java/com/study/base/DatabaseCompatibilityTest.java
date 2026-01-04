package com.study.base;

import com.study.base.repository.UserRepository;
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

import static org.assertj.core.api.Assertions.assertThat;

class DatabaseCompatibilityTest {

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
        UserRepository userRepository;

        @DynamicPropertySource
        static void mysqlProperties(DynamicPropertyRegistry registry) {
            registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
            registry.add("spring.datasource.username", MYSQL::getUsername);
            registry.add("spring.datasource.password", MYSQL::getPassword);
            registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
            registry.add("spring.flyway.locations", () -> "classpath:db/migration/common,classpath:db/migration/mysql");
        }

        @Test
        void flyway_and_jpa_should_work_on_mysql() {
            assertThat(userRepository.count()).isZero();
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
        UserRepository userRepository;

        @DynamicPropertySource
        static void postgresProperties(DynamicPropertyRegistry registry) {
            registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
            registry.add("spring.datasource.username", POSTGRES::getUsername);
            registry.add("spring.datasource.password", POSTGRES::getPassword);
            registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
            registry.add("spring.flyway.locations", () -> "classpath:db/migration/common,classpath:db/migration/postgres");
        }

        @Test
        void flyway_and_jpa_should_work_on_postgres() {
            assertThat(userRepository.count()).isZero();
        }
    }
}
