package com.jobportal.backend.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration
public class DatabaseConfig {
    // Validate before Hikari, Hibernate or SQL initialization can open a
    // connection.
    @Bean
    HikariDataSource dataSource(Environment env) {
        String mode = env.getRequiredProperty("app.environment");
        String url = env.getRequiredProperty("spring.datasource.url");
        checkTarget(mode, url);
        if ("local".equals(mode) || "compose".equals(mode)) {
            // Spring environment variables normally override application properties.
            // Never use inherited production credentials, even with a local URL.
            for (String key : new String[] { "URL", "USERNAME", "PASSWORD" }) {
                if (env.containsProperty("SPRING_DATASOURCE_" + key)) {
                    throw new IllegalStateException("Unset SPRING_DATASOURCE_" + key + " for local development");
                }
            }
        }
        if ("production".equals(mode) || "preview".equals(mode)) {
            if (!env.matchesProfiles("production".equals(mode) ? "prod" : "preview")
                    || env.matchesProfiles("local", "test")
                    || ("production".equals(mode) ? env.matchesProfiles("preview") : env.matchesProfiles("prod"))) {
                throw new IllegalStateException("Production requires the prod profile alone");
            }
            if (!("production".equals(mode) ? "main" : "develop")
                    .equals(env.getProperty("RENDER_GIT_BRANCH", "production".equals(mode) ? "main" : "develop"))) {
                throw new IllegalStateException("Production deployments must use main");
            }
            for (String origin : env.getRequiredProperty("app.cors.allowed-origins").split(",")) {
                if (!origin.trim().matches("https://[a-zA-Z0-9.-]+(:[0-9]+)?") ||
                        origin.toLowerCase().contains("localhost") || origin.contains("127.0.0.1")) {
                    throw new IllegalStateException("Use explicit HTTPS production frontend origins");
                }
            }
        }
        HikariDataSource pool = new HikariDataSource();
        pool.setJdbcUrl(url);
        pool.setUsername(env.getRequiredProperty("spring.datasource.username"));
        pool.setPassword(env.getRequiredProperty("spring.datasource.password"));
        return pool;
    }

    static void checkTarget(String mode, String url) {
        boolean allowed = switch (mode) {
            case "test" -> url.equals("jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE");
            case "local" -> url.equals("jdbc:postgresql://localhost:5432/talentsync")
                    || url.equals("jdbc:postgresql://127.0.0.1:5432/talentsync");
            case "compose" -> url.equals("jdbc:postgresql://postgres:5432/talentsync");
            case "production", "preview" -> url.matches("jdbc:(postgresql|mysql)://[a-zA-Z0-9.-]+(:[0-9]+)?/[^/]+")
                    && !url.contains("//localhost") && !url.contains("//127.") && !url.contains("//postgres:");
            default -> false;
        };
        if (!allowed) {
            throw new IllegalStateException(
                    "Database target rejected for this environment. Check profile and JDBC URL.");
        }
    }
}
