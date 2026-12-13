package com.agrinexus;

import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import static org.junit.jupiter.api.Assertions.*;

class ProdStartupRejectionTests {

    private static final String VALID_JWT = "ProductionValidJwtSecretKeyWithOver32Chars!";
    private static final String VALID_MYSQL_URL = "jdbc:mysql://db.invalid:3306/agrinexus_db?sslMode=REQUIRED";

    @Test
    void prodStartupRejectsH2Url() {
        Throwable thrown = assertThrows(Throwable.class, () -> {
            try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(AgrinexusBackendApplication.class)
                    .web(WebApplicationType.SERVLET)
                    .properties(
                            "server.port=0",
                            "SPRING_PROFILES_ACTIVE=prod",
                            "JWT_SECRET=" + VALID_JWT,
                            "DB_URL=jdbc:h2:mem:forbidden_prod_db;DB_CLOSE_DELAY=-1;MODE=MySQL",
                            "DB_USERNAME=sa",
                            "DB_PASSWORD=",
                            "spring.flyway.enabled=false"
                    )
                    .run()) {
                fail("Context should not start with jdbc:h2: URL in prod profile");
            }
        });

        assertRootCauseContains(thrown, "H2");
    }

    @Test
    void prodStartupRejectsShortJwtSecret() {
        Throwable thrown = assertThrows(Throwable.class, () -> {
            try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(AgrinexusBackendApplication.class)
                    .web(WebApplicationType.SERVLET)
                    .properties(
                            "server.port=0",
                            "SPRING_PROFILES_ACTIVE=prod",
                            "JWT_SECRET=too-short",
                            "DB_URL=" + VALID_MYSQL_URL,
                            "DB_USERNAME=avnadmin",
                            "DB_PASSWORD=secret",
                            "spring.flyway.enabled=false"
                    )
                    .run()) {
                fail("Context should not start with short JWT_SECRET in prod profile");
            }
        });

        assertRootCauseContains(thrown, "JWT_SECRET");
    }

    @Test
    void prodStartupRejectsBlankDbUrl() {
        Throwable thrown = assertThrows(Throwable.class, () -> {
            try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(AgrinexusBackendApplication.class)
                    .web(WebApplicationType.SERVLET)
                    .properties(
                            "server.port=0",
                            "SPRING_PROFILES_ACTIVE=prod",
                            "JWT_SECRET=" + VALID_JWT,
                            "DB_URL=",
                            "DB_USERNAME=avnadmin",
                            "DB_PASSWORD=secret",
                            "spring.flyway.enabled=false"
                    )
                    .run()) {
                fail("Context should not start with blank DB_URL in prod profile");
            }
        });

        assertRootCauseContains(thrown, "DB_URL");
    }

    @Test
    void prodStartupRejectsCreateOrCreateDropDdlAuto() {
        Throwable thrown = assertThrows(Throwable.class, () -> {
            try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(AgrinexusBackendApplication.class)
                    .web(WebApplicationType.SERVLET)
                    .properties(
                            "server.port=0",
                            "SPRING_PROFILES_ACTIVE=prod",
                            "JWT_SECRET=" + VALID_JWT,
                            "DB_URL=" + VALID_MYSQL_URL,
                            "DB_USERNAME=avnadmin",
                            "DB_PASSWORD=secret",
                            "SPRING_JPA_HIBERNATE_DDL_AUTO=create-drop",
                            "spring.flyway.enabled=false"
                    )
                    .run()) {
                fail("Context should not start with ddl-auto=create-drop in prod profile");
            }
        });

        assertRootCauseContains(thrown, "ddl-auto");
    }

    @Test
    void prodStartupRejectsWildcardCorsOrigin() {
        Throwable thrown = assertThrows(Throwable.class, () -> {
            try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(AgrinexusBackendApplication.class)
                    .web(WebApplicationType.SERVLET)
                    .properties(
                            "server.port=0",
                            "SPRING_PROFILES_ACTIVE=prod",
                            "JWT_SECRET=" + VALID_JWT,
                            "DB_URL=" + VALID_MYSQL_URL,
                            "DB_USERNAME=avnadmin",
                            "DB_PASSWORD=secret",
                            "CORS_ALLOWED_ORIGINS=https://*.vercel.app",
                            "spring.flyway.enabled=false"
                    )
                    .run()) {
                fail("Context should not start with wildcard CORS_ALLOWED_ORIGINS in prod profile");
            }
        });

        assertRootCauseContains(thrown, "CORS_ALLOWED_ORIGINS");
    }

    @Test
    void prodStartupRejectsNonHttpsCorsOrigin() {
        Throwable thrown = assertThrows(Throwable.class, () -> {
            try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(AgrinexusBackendApplication.class)
                    .web(WebApplicationType.SERVLET)
                    .properties(
                            "server.port=0",
                            "SPRING_PROFILES_ACTIVE=prod",
                            "JWT_SECRET=" + VALID_JWT,
                            "DB_URL=" + VALID_MYSQL_URL,
                            "DB_USERNAME=avnadmin",
                            "DB_PASSWORD=secret",
                            "CORS_ALLOWED_ORIGINS=http://agrinexus-ai-frontend.vercel.app",
                            "spring.flyway.enabled=false"
                    )
                    .run()) {
                fail("Context should not start with non-https CORS_ALLOWED_ORIGINS in prod profile");
            }
        });

        assertRootCauseContains(thrown, "https://");
    }

    @Test
    void prodStartupRejectsEmptyCorsOrigin() {
        Throwable thrown = assertThrows(Throwable.class, () -> {
            try (ConfigurableApplicationContext ctx = new SpringApplicationBuilder(AgrinexusBackendApplication.class)
                    .web(WebApplicationType.SERVLET)
                    .properties(
                            "server.port=0",
                            "SPRING_PROFILES_ACTIVE=prod",
                            "JWT_SECRET=" + VALID_JWT,
                            "DB_URL=" + VALID_MYSQL_URL,
                            "DB_USERNAME=avnadmin",
                            "DB_PASSWORD=secret",
                            "CORS_ALLOWED_ORIGINS=",
                            "spring.flyway.enabled=false"
                    )
                    .run()) {
                fail("Context should not start with empty CORS_ALLOWED_ORIGINS in prod profile");
            }
        });

        assertRootCauseContains(thrown, "CORS_ALLOWED_ORIGINS");
    }

    private void assertRootCauseContains(Throwable ex, String expectedFragment) {
        Throwable current = ex;
        StringBuilder trace = new StringBuilder();
        while (current != null) {
            if (current.getMessage() != null) {
                trace.append(current.getMessage()).append(" | ");
            }
            current = current.getCause();
        }
        String combined = trace.toString();
        assertTrue(combined.contains(expectedFragment),
                "Expected failure message containing '" + expectedFragment + "', got: " + combined);
    }
}
