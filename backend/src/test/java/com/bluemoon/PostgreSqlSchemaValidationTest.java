package com.bluemoon;

import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies PostgreSQL, Flyway migrations and Hibernate schema validation when
 * RUN_PG_SCHEMA_TEST=true and DB_URL/DB_USERNAME/DB_PASSWORD are set.
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "RUN_PG_SCHEMA_TEST", matches = "true")
class PostgreSqlSchemaValidationTest {

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    void flywayAndHibernateValidateAllEntities() {
        assertThat(entityManagerFactory).isNotNull();
        assertThat(entityManagerFactory.getMetamodel().getEntities()).hasSize(30);
    }
}
