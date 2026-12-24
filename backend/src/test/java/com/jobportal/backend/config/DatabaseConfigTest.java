package com.jobportal.backend.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import static org.junit.jupiter.api.Assertions.*;

class DatabaseConfigTest {
    @Test
    void inheritedCredentialsAndDevelopmentDeploymentsAreRejected() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("app.environment", "local")
                .withProperty("spring.datasource.url", "jdbc:postgresql://localhost:5432/talentsync")
                .withProperty("spring.datasource.username", "example")
                .withProperty("spring.datasource.password", "example");
        DatabaseConfig config = new DatabaseConfig();
        try (var pool = config.dataSource(env)) {
            assertTrue(pool.getJdbcUrl().contains("localhost"));
        }
        env.setProperty("SPRING_DATASOURCE_PASSWORD", "inherited");
        assertThrows(IllegalStateException.class, () -> config.dataSource(env));
        env.setActiveProfiles("prod");
        env.setProperty("app.environment", "production");
        env.setProperty("spring.datasource.url", "jdbc:postgresql://db.example.org:5432/app");
        env.setProperty("app.cors.allowed-origins", "https://app.example.org");
        env.setProperty("RENDER_GIT_BRANCH", "develop");
        assertThrows(IllegalStateException.class, () -> config.dataSource(env));
        env.setProperty("RENDER_GIT_BRANCH", "main");
        try (var pool = config.dataSource(env)) {
            assertTrue(pool.getJdbcUrl().contains("db.example.org"));
        }
    }

    @Test
    void localOnlyAcceptsTheLocalDatabase() {
        String local = "jdbc:postgresql://localhost:5432/talentsync";
        DatabaseConfig.checkTarget("local", local);
        assertThrows(IllegalStateException.class, () -> DatabaseConfig.checkTarget("local", local + "?service=cloud"));
        assertThrows(IllegalStateException.class, () -> DatabaseConfig.checkTarget("production", local));
        DatabaseConfig.checkTarget("compose", "jdbc:postgresql://postgres:5432/talentsync");
    }

    @Test
    void rejectsCloudOverridesBeforeOpeningPool() {
        for (String mode : new String[] { "local", "test", "compose", "production" }) {
            MockEnvironment env = new MockEnvironment()
                    .withProperty("app.environment", mode)
                    .withProperty("spring.datasource.url", "jdbc:postgresql://cloud.example.com:5432/talentsync")
                    .withProperty("spring.datasource.username", "example")
                    .withProperty("spring.datasource.password", "example");
            assertThrows(IllegalStateException.class, () -> new DatabaseConfig().dataSource(env));
        }
    }

    @Test
    void previewUsesDevelopAndExcludesOtherProfiles() {
        MockEnvironment env = new MockEnvironment().withProperty("app.environment", "preview")
                .withProperty("spring.datasource.url", "jdbc:postgresql://db.example.org:5432/app")
                .withProperty("spring.datasource.username", "example")
                .withProperty("spring.datasource.password", "example")
                .withProperty("app.cors.allowed-origins", "https://preview.example.org")
                .withProperty("RENDER_GIT_BRANCH", "main");
        env.setActiveProfiles("preview");
        DatabaseConfig config = new DatabaseConfig();
        assertThrows(IllegalStateException.class, () -> config.dataSource(env));
        env.setProperty("RENDER_GIT_BRANCH", "develop");
        try (var pool = config.dataSource(env)) {
            assertTrue(pool.getJdbcUrl().contains("db.example.org"));
        }
        env.setActiveProfiles("preview", "prod");
        assertThrows(IllegalStateException.class, () -> config.dataSource(env));
        assertThrows(IllegalStateException.class,
                () -> DatabaseConfig.checkTarget("preview", "jdbc:postgresql://localhost:5432/talentsync"));
    }
}
