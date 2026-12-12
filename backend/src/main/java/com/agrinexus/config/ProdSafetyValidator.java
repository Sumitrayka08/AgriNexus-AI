package com.agrinexus.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Enforces fail-fast production configuration invariants at startup whenever the 'prod' profile is active.
 */
@Component
public class ProdSafetyValidator {

    private static final Logger log = LoggerFactory.getLogger(ProdSafetyValidator.class);
    private static final int MIN_JWT_SECRET_LENGTH = 32;

    private final Environment environment;
    private final String jwtSecret;
    private final String datasourceUrl;
    private final String ddlAuto;

    public ProdSafetyValidator(
            Environment environment,
            @Value("${jwt.secret:}") String jwtSecret,
            @Value("${spring.datasource.url:${DB_URL:${DATABASE_URL:}}}") String datasourceUrl,
            @Value("${spring.jpa.hibernate.ddl-auto:validate}") String ddlAuto) {
        this.environment = environment;
        this.jwtSecret = jwtSecret;
        this.datasourceUrl = datasourceUrl;
        this.ddlAuto = ddlAuto;
    }

    @PostConstruct
    public void validateProductionConfiguration() {
        if (!environment.acceptsProfiles(Profiles.of("prod"))) {
            return;
        }

        if (jwtSecret == null || jwtSecret.isBlank()
                || jwtSecret.length() < MIN_JWT_SECRET_LENGTH
                || jwtSecret.getBytes(StandardCharsets.UTF_8).length < MIN_JWT_SECRET_LENGTH) {
            throw new IllegalStateException(
                    "Production safety check failed: JWT_SECRET must be configured and at least 32 characters in the 'prod' profile.");
        }

        String normalizedUrl = datasourceUrl != null ? datasourceUrl.trim() : "";
        if (normalizedUrl.isBlank()) {
            throw new IllegalStateException(
                    "Production safety check failed: DB_URL / spring.datasource.url must be configured in the 'prod' profile.");
        }
        if (normalizedUrl.toLowerCase(Locale.ROOT).startsWith("jdbc:h2:")) {
            throw new IllegalStateException(
                    "Production safety check failed: H2 database URLs are forbidden in the 'prod' profile.");
        }

        String normalizedDdl = ddlAuto != null ? ddlAuto.trim().toLowerCase(Locale.ROOT) : "";
        if ("create".equals(normalizedDdl) || "create-drop".equals(normalizedDdl)) {
            throw new IllegalStateException(
                    "Production safety check failed: spring.jpa.hibernate.ddl-auto='" + ddlAuto
                            + "' is forbidden in 'prod' (destructive schema reset risk). Use 'validate' or 'none'.");
        }

        boolean swaggerEnabled = environment.getProperty("springdoc.swagger-ui.enabled", Boolean.class, false);
        log.info("Production safety checks passed (ddl-auto={}, swagger-ui.enabled={}).", normalizedDdl, swaggerEnabled);
    }
}
