package com.agrinexus.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.EnvironmentAware;
import org.springframework.core.Ordered;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Enforces fail-fast production configuration invariants before DataSource, Flyway, or Hibernate initialize
 * whenever the 'prod' profile is active.
 */
@Component
public class ProdSafetyValidator implements BeanFactoryPostProcessor, EnvironmentAware, Ordered {

    private static final Logger log = LoggerFactory.getLogger(ProdSafetyValidator.class);
    private static final int MIN_JWT_SECRET_LENGTH = 32;

    private Environment environment;

    @Override
    public void setEnvironment(Environment environment) {
        this.environment = environment;
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) throws BeansException {
        validateProductionConfiguration(this.environment);
    }

    public void validateProductionConfiguration(Environment env) {
        if (env == null || !env.acceptsProfiles(Profiles.of("prod"))) {
            return;
        }

        String jwtSecret = firstNonBlank(env.getProperty("jwt.secret"), env.getProperty("JWT_SECRET"));
        if (jwtSecret == null || jwtSecret.length() < MIN_JWT_SECRET_LENGTH
                || jwtSecret.getBytes(StandardCharsets.UTF_8).length < MIN_JWT_SECRET_LENGTH) {
            throw new IllegalStateException(
                    "Production safety check failed: JWT_SECRET must be configured and at least 32 characters in the 'prod' profile.");
        }

        String datasourceUrl = firstNonBlank(
                env.getProperty("spring.datasource.url"),
                env.getProperty("DB_URL"),
                env.getProperty("SPRING_DATASOURCE_URL"),
                env.getProperty("DATABASE_URL")
        );
        if (datasourceUrl == null) {
            throw new IllegalStateException(
                    "Production safety check failed: DB_URL / spring.datasource.url must be configured in the 'prod' profile.");
        }
        if (datasourceUrl.toLowerCase(Locale.ROOT).startsWith("jdbc:h2:")) {
            throw new IllegalStateException(
                    "Production safety check failed: H2 database URLs are forbidden in the 'prod' profile.");
        }

        String ddlAuto = firstNonBlank(
                env.getProperty("spring.jpa.hibernate.ddl-auto"),
                env.getProperty("SPRING_JPA_HIBERNATE_DDL_AUTO"),
                "validate"
        );
        String normalizedDdl = ddlAuto.toLowerCase(Locale.ROOT);
        if ("create".equals(normalizedDdl) || "create-drop".equals(normalizedDdl)) {
            throw new IllegalStateException(
                    "Production safety check failed: spring.jpa.hibernate.ddl-auto='" + ddlAuto
                            + "' is forbidden in 'prod' (destructive schema reset risk). Use 'validate' or 'none'.");
        }

        boolean swaggerEnabled = Boolean.TRUE.equals(
                env.getProperty("springdoc.swagger-ui.enabled", Boolean.class, false));

        int corsOriginCount = validateProdCorsOrigins(env);
        log.info("Production safety checks passed (ddl-auto={}, swagger-ui.enabled={}, corsOriginsCount={}).",
                normalizedDdl, swaggerEnabled, corsOriginCount);
    }

    private int validateProdCorsOrigins(Environment env) {
        String rawOrigins = env.getProperty("CORS_ALLOWED_ORIGINS");
        if (rawOrigins == null) {
            rawOrigins = env.getProperty("agrinexus.cors.allowed-origins");
        }
        if (rawOrigins == null) {
            rawOrigins = "https://agrinexus-ai-frontend.vercel.app";
        }
        if (rawOrigins.isBlank()) {
            throw new IllegalStateException(
                    "Production safety check failed: CORS_ALLOWED_ORIGINS must not be empty in the 'prod' profile.");
        }

        String[] tokens = rawOrigins.split(",", -1);
        for (String token : tokens) {
            String origin = token.trim();
            if (origin.isEmpty()) {
                throw new IllegalStateException(
                        "Production safety check failed: CORS_ALLOWED_ORIGINS contains an empty origin entry in the 'prod' profile.");
            }
            if (origin.contains("*")) {
                throw new IllegalStateException(
                        "Production safety check failed: CORS_ALLOWED_ORIGINS must not contain wildcard '*' in the 'prod' profile (wildcards are disallowed with credentials).");
            }
            if (!isValidHttpsOrigin(origin)) {
                throw new IllegalStateException(
                        "Production safety check failed: CORS_ALLOWED_ORIGINS entries must be exact https:// origins in the 'prod' profile (invalid: '"
                                + origin + "').");
            }
        }
        return tokens.length;
    }

    private boolean isValidHttpsOrigin(String origin) {
        if (!origin.toLowerCase(Locale.ROOT).startsWith("https://")) {
            return false;
        }
        try {
            URI uri = URI.create(origin);
            return "https".equalsIgnoreCase(uri.getScheme())
                    && uri.getHost() != null
                    && !uri.getHost().isBlank();
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private String firstNonBlank(String... candidates) {
        if (candidates == null) {
            return null;
        }
        for (String candidate : candidates) {
            if (candidate != null && !candidate.isBlank()) {
                return candidate.trim();
            }
        }
        return null;
    }
}
