package com.agrinexus;

import com.agrinexus.config.DataSourceConfig;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.sql.DataSource;
import java.sql.Connection;

import static org.junit.jupiter.api.Assertions.*;

class DevFallbackTests {

    @Test
    void dataSourceFallsBackToH2WhenDevFallbackEnabledAndMysqlUnreachable() throws Exception {
        DataSourceConfig config = new DataSourceConfig();
        ReflectionTestUtils.setField(config, "rawUrl", "jdbc:mysql://127.0.0.1:1/agrinexus_db");
        ReflectionTestUtils.setField(config, "rawUsername", "root");
        ReflectionTestUtils.setField(config, "rawPassword", "");
        ReflectionTestUtils.setField(config, "explicitDriver", "com.mysql.cj.jdbc.Driver");
        ReflectionTestUtils.setField(config, "devH2FallbackEnabled", true);

        DataSource ds = config.dataSource();
        assertNotNull(ds);
        try (Connection conn = ds.getConnection()) {
            String url = conn.getMetaData().getURL();
            assertTrue(url.startsWith("jdbc:h2:mem:agrinexus_dev"), "Expected H2 fallback URL, got: " + url);
        }
    }
}
