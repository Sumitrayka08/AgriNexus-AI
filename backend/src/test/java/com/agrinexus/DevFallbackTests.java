package com.agrinexus;

import com.agrinexus.config.DataSourceConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.util.ReflectionTestUtils;

import javax.sql.DataSource;
import java.sql.Connection;

import static org.junit.jupiter.api.Assertions.*;

class DevFallbackTests {

    @Test
    void dataSourceFallsBackToH2WhenAutoModeAndMysqlUnreachable() throws Exception {
        DataSourceConfig config = new DataSourceConfig();
        ReflectionTestUtils.setField(config, "rawUrl", "jdbc:mysql://127.0.0.1:1/agrinexus_dev");
        ReflectionTestUtils.setField(config, "rawUsername", "root");
        ReflectionTestUtils.setField(config, "rawPassword", "");
        ReflectionTestUtils.setField(config, "explicitDriver", "com.mysql.cj.jdbc.Driver");
        ReflectionTestUtils.setField(config, "devH2FallbackEnabled", true);
        ReflectionTestUtils.setField(config, "localDbMode", "auto");

        DataSource ds = config.dataSource();
        assertNotNull(ds);
        try (Connection conn = ds.getConnection()) {
            String url = conn.getMetaData().getURL();
            assertTrue(url.startsWith("jdbc:h2:mem:agrinexus_dev"), "Expected H2 fallback URL, got: " + url);
        }
    }

    @Test
    void dataSourceUsesH2ImmediatelyWhenLocalDbModeIsH2() throws Exception {
        DataSourceConfig config = new DataSourceConfig();
        ReflectionTestUtils.setField(config, "rawUrl", "jdbc:mysql://127.0.0.1:1/agrinexus_dev");
        ReflectionTestUtils.setField(config, "rawUsername", "root");
        ReflectionTestUtils.setField(config, "rawPassword", "");
        ReflectionTestUtils.setField(config, "explicitDriver", "com.mysql.cj.jdbc.Driver");
        ReflectionTestUtils.setField(config, "localDbMode", "h2");

        DataSource ds = config.dataSource();
        assertNotNull(ds);
        try (Connection conn = ds.getConnection()) {
            String url = conn.getMetaData().getURL();
            assertTrue(url.startsWith("jdbc:h2:mem:agrinexus_dev"), "Expected H2 URL, got: " + url);
        }
    }

    @Test
    void dataSourceFailsLoudlyWhenLocalDbModeIsMysqlAndUnreachable() {
        DataSourceConfig config = new DataSourceConfig();
        ReflectionTestUtils.setField(config, "rawUrl", "jdbc:mysql://127.0.0.1:1/agrinexus_dev");
        ReflectionTestUtils.setField(config, "rawUsername", "root");
        ReflectionTestUtils.setField(config, "rawPassword", "");
        ReflectionTestUtils.setField(config, "explicitDriver", "com.mysql.cj.jdbc.Driver");
        ReflectionTestUtils.setField(config, "devH2FallbackEnabled", true);
        ReflectionTestUtils.setField(config, "localDbMode", "mysql");

        IllegalStateException ex = assertThrows(IllegalStateException.class, config::dataSource);
        assertTrue(ex.getMessage().contains("LOCAL_DB_MODE=mysql"));
    }

    @Test
    void prodProfileRejectsH2UrlEvenWhenFallbackPropertiesAreSet() {
        MockEnvironment prodEnv = new MockEnvironment();
        prodEnv.setActiveProfiles("prod");
        DataSourceConfig config = new DataSourceConfig(prodEnv);
        ReflectionTestUtils.setField(config, "rawUrl", "jdbc:h2:mem:prod_attempt");
        ReflectionTestUtils.setField(config, "rawUsername", "sa");
        ReflectionTestUtils.setField(config, "rawPassword", "");
        ReflectionTestUtils.setField(config, "explicitDriver", "");
        ReflectionTestUtils.setField(config, "devH2FallbackEnabled", true);
        ReflectionTestUtils.setField(config, "localDbMode", "h2");

        IllegalStateException ex = assertThrows(IllegalStateException.class, config::dataSource);
        assertTrue(ex.getMessage().contains("prod"));
    }

    @Test
    void prodProfileIgnoresDevFallbackPropertiesAndUsesMysqlDriver() {
        MockEnvironment prodEnv = new MockEnvironment();
        prodEnv.setActiveProfiles("prod");
        DataSourceConfig config = new DataSourceConfig(prodEnv);
        ReflectionTestUtils.setField(config, "rawUrl", "jdbc:mysql://prod-db.invalid:3306/agrinexus_db");
        ReflectionTestUtils.setField(config, "rawUsername", "avnadmin");
        ReflectionTestUtils.setField(config, "rawPassword", "placeholder-pass");
        ReflectionTestUtils.setField(config, "explicitDriver", "");
        ReflectionTestUtils.setField(config, "devH2FallbackEnabled", true);
        ReflectionTestUtils.setField(config, "localDbMode", "h2");

        try (HikariDataSource ds = (HikariDataSource) config.dataSource()) {
            assertEquals("com.mysql.cj.jdbc.Driver", ds.getDriverClassName());
            assertFalse(ds.getJdbcUrl().startsWith("jdbc:h2:"));
        } catch (Exception poolException) {
            assertTrue(poolException.getMessage() != null && !poolException.getMessage().contains("jdbc:h2:"),
                    "Prod must attempt MySQL driver instead of H2: " + poolException.getMessage());
        }
    }
}
