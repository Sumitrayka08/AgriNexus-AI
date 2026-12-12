package com.agrinexus.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

import javax.sql.DataSource;
import java.net.URI;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Locale;

@Configuration
public class DataSourceConfig {

    private static final Logger log = LoggerFactory.getLogger(DataSourceConfig.class);

    private final Environment environment;

    @Value("${spring.datasource.url:${DB_URL:${DATABASE_URL:}}}")
    private String rawUrl;

    @Value("${spring.datasource.username:${DB_USERNAME:avnadmin}}")
    private String rawUsername;

    @Value("${spring.datasource.password:${DB_PASSWORD:}}")
    private String rawPassword;

    @Value("${spring.datasource.driver-class-name:}")
    private String explicitDriver;

    @Value("${agrinexus.dev.h2-fallback-enabled:false}")
    private boolean devH2FallbackEnabled;

    @Value("${agrinexus.dev.local-db-mode:prod}")
    private String localDbMode;

    public DataSourceConfig() {
        this.environment = null;
    }

    @Autowired
    public DataSourceConfig(Environment environment) {
        this.environment = environment;
    }

    private boolean isProdProfileActive() {
        return environment != null && environment.acceptsProfiles(Profiles.of("prod"));
    }

    @Bean
    @Primary
    public DataSource dataSource() {
        HikariConfig config = new HikariConfig();
        boolean isProd = isProdProfileActive();

        String url = rawUrl != null ? rawUrl.trim() : "";
        String username = rawUsername != null ? rawUsername.trim() : "";
        String password = rawPassword != null ? rawPassword : "";
        String driver = explicitDriver != null ? explicitDriver.trim() : "";

        if (isProd) {
            if (url.isBlank()) {
                throw new IllegalStateException(
                        "Production safety check failed: DB_URL / spring.datasource.url must be configured when the 'prod' profile is active.");
            }
            if (url.toLowerCase(Locale.ROOT).startsWith("jdbc:h2:") || "org.h2.Driver".equalsIgnoreCase(driver)) {
                throw new IllegalStateException(
                        "Production safety check failed: H2 database URLs and org.h2.Driver are forbidden in the 'prod' profile.");
            }
        }

        // Check if H2 in-memory test database (only permitted outside prod profile)
        if (!isProd && url.toLowerCase(Locale.ROOT).startsWith("jdbc:h2:")) {
            log.info("Configuring H2 in-memory test database: {}", url);
            config.setJdbcUrl(url);
            config.setUsername(username.isEmpty() ? "sa" : username);
            config.setPassword(password);
            config.setDriverClassName("org.h2.Driver");
            return new HikariDataSource(config);
        }

        // Handle standard MySQL URI format e.g. mysql://user:pass@host:port/dbname?params
        if (url.startsWith("mysql://")) {
            try {
                URI uri = URI.create(url);
                String userInfo = uri.getUserInfo();
                if (userInfo != null && !userInfo.isEmpty()) {
                    String[] parts = userInfo.split(":", 2);
                    if (parts.length > 0 && !parts[0].isEmpty()) {
                        username = parts[0];
                    }
                    if (parts.length > 1) {
                        password = parts[1];
                    }
                }
                String host = uri.getHost();
                int port = uri.getPort() > 0 ? uri.getPort() : 3306;
                String path = uri.getPath();
                String query = uri.getQuery();

                StringBuilder sb = new StringBuilder("jdbc:mysql://")
                        .append(host)
                        .append(":")
                        .append(port)
                        .append(path != null ? path : "");

                sb.append("?sslMode=REQUIRED&allowPublicKeyRetrieval=true&serverTimezone=UTC");
                if (query != null && !query.isEmpty()) {
                    for (String param : query.split("&")) {
                        String lower = param.toLowerCase();
                        if (!lower.startsWith("ssl-mode") && !lower.startsWith("sslmode")
                                && !lower.startsWith("allowpublickeyretrieval") && !lower.startsWith("servertimezone")) {
                            sb.append("&").append(param);
                        }
                    }
                }
                url = sb.toString();
            } catch (Exception e) {
                log.warn("Failed to parse mysql:// URI as standard URI, falling back to prefix prepending: {}", e.getMessage());
                url = "jdbc:" + url;
            }
        }

        // Ensure jdbc: prefix
        if (!url.isEmpty() && !url.startsWith("jdbc:")) {
            url = "jdbc:" + url;
        }

        // Normalize ssl-mode to sslMode for MySQL Connector/J
        if (url.contains("ssl-mode=")) {
            url = url.replace("ssl-mode=REQUIRED", "sslMode=REQUIRED")
                     .replace("ssl-mode=required", "sslMode=REQUIRED")
                     .replace("ssl-mode=PREFERRED", "sslMode=PREFERRED")
                     .replace("ssl-mode=preferred", "sslMode=PREFERRED");
        }

        // Ensure sslMode is present for cloud MySQL
        if (!url.isEmpty() && !url.contains("sslMode=") && !url.contains("useSSL=")) {
            url += (url.contains("?") ? "&" : "?") + "sslMode=REQUIRED";
        }

        // Ensure allowPublicKeyRetrieval=true for caching_sha2_password authentication
        if (!url.isEmpty() && !url.contains("allowPublicKeyRetrieval=")) {
            url += (url.contains("?") ? "&" : "?") + "allowPublicKeyRetrieval=true";
        }

        // Ensure serverTimezone=UTC for consistent timestamp handling
        if (!url.isEmpty() && !url.contains("serverTimezone=")) {
            url += (url.contains("?") ? "&" : "?") + "serverTimezone=UTC";
        }

        if (driver.isEmpty()) {
            driver = "com.mysql.cj.jdbc.Driver";
        }

        // Mask credentials for logging
        String sanitizedUrl = url.replaceAll(":[^/@]+@", ":****@");

        if (isProd) {
            if (url.toLowerCase(Locale.ROOT).startsWith("jdbc:h2:") || "org.h2.Driver".equalsIgnoreCase(driver)) {
                throw new IllegalStateException(
                        "Production safety check failed: H2 database is forbidden when the 'prod' profile is active.");
            }
            if ("h2".equalsIgnoreCase(localDbMode) || devH2FallbackEnabled) {
                log.warn("Ignoring agrinexus.dev.* database fallback properties because 'prod' profile is active.");
            }
        } else {
            String mode = localDbMode != null ? localDbMode.trim().toLowerCase(Locale.ROOT) : "auto";
            String h2Url = "jdbc:h2:mem:agrinexus_dev;DB_CLOSE_DELAY=-1;MODE=MySQL";

            if ("h2".equals(mode)) {
                log.warn("LOCAL_DB_MODE=h2: starting directly on in-memory H2 database ({}); data will NOT persist across restarts.", h2Url);
                return createH2FallbackDataSource(config, h2Url);
            }

            if ("mysql".equals(mode)) {
                Exception failure = probeDatabaseFailure(url, username, password);
                if (failure != null) {
                    String causeText = failure.getCause() != null ? failure.getCause().toString() : "none";
                    log.error("LOCAL_DB_MODE=mysql: failed to connect to MySQL at {} as user '{}'. Exception: {} | Cause: {}",
                            sanitizedUrl, username, failure.getMessage(), causeText);
                    throw new IllegalStateException(
                            "LOCAL_DB_MODE=mysql failed to connect to MySQL at " + sanitizedUrl
                                    + " (user='" + username + "'): " + failure.getMessage()
                                    + ". Update DB_URL/DB_USERNAME/DB_PASSWORD in backend/.env.local or set LOCAL_DB_MODE=h2.",
                            failure);
                }
            } else if ("auto".equals(mode) || devH2FallbackEnabled) {
                Exception failure = probeDatabaseFailure(url, username, password);
                if (failure != null) {
                    String causeText = failure.getCause() != null ? failure.getCause().toString() : "none";
                    log.warn("\n================================================================================\n"
                            + "  LOCAL DB FALLBACK ACTIVE: MySQL connection failed -> using IN-MEMORY H2\n"
                            + "  Target URL : {}\n"
                            + "  Username   : {}\n"
                            + "  Exception  : {} ({})\n"
                            + "  Cause      : {}\n"
                            + "  Note       : Local data will NOT persist across restarts until MySQL works.\n"
                            + "               Set LOCAL_DB_MODE=mysql in backend/.env.local to require MySQL.\n"
                            + "================================================================================",
                            sanitizedUrl, username, failure.getClass().getSimpleName(), failure.getMessage(), causeText);
                    return createH2FallbackDataSource(config, h2Url);
                }
            }
        }

        log.info("Configuring MySQL DataSource -> Target JDBC URL: {}, Username: {}, Driver: {}",
                sanitizedUrl, username, driver);

        config.setJdbcUrl(url);
        config.setUsername(username);
        config.setPassword(password);
        config.setDriverClassName(driver);

        config.setConnectionTimeout(30000);
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setIdleTimeout(600000);
        config.setMaxLifetime(1800000);

        return new HikariDataSource(config);
    }

    private DataSource createH2FallbackDataSource(HikariConfig config, String h2Url) {
        if (isProdProfileActive()) {
            throw new IllegalStateException(
                    "Production safety check failed: H2 fallback cannot be initialized when the 'prod' profile is active.");
        }
        config.setJdbcUrl(h2Url);
        config.setUsername("sa");
        config.setPassword("");
        config.setDriverClassName("org.h2.Driver");
        return new HikariDataSource(config);
    }

    private Exception probeDatabaseFailure(String jdbcUrl, String username, String password) {
        if (jdbcUrl == null || jdbcUrl.isBlank()) {
            return new IllegalArgumentException("JDBC URL is blank");
        }
        int previousTimeout = DriverManager.getLoginTimeout();
        DriverManager.setLoginTimeout(2);
        try (Connection conn = DriverManager.getConnection(jdbcUrl, username, password)) {
            if (conn != null && !conn.isClosed()) {
                return null;
            }
            return new IllegalStateException("JDBC connection returned closed or null");
        } catch (Exception e) {
            return e;
        } finally {
            DriverManager.setLoginTimeout(previousTimeout);
        }
    }
}
