package com.agrinexus;

import org.hibernate.boot.model.TypeContributions;
import org.hibernate.dialect.H2Dialect;
import org.hibernate.service.ServiceRegistry;
import org.hibernate.type.SqlTypes;
import org.hibernate.type.descriptor.sql.internal.DdlTypeImpl;
import org.hibernate.type.descriptor.sql.spi.DdlTypeRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.TestPropertySource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@TestPropertySource(properties = {
        "JWT_SECRET=TestSecretKeyForMavenBuildsWithSufficientLength32Bytes!",
        "spring.datasource.url=jdbc:h2:mem:flywayvalidatedb;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=com.agrinexus.FlywaySchemaValidationTests$H2MysqlLobCompatDialect",
        "spring.jpa.properties.hibernate.dialect=com.agrinexus.FlywaySchemaValidationTests$H2MysqlLobCompatDialect",
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true"
})
class FlywaySchemaValidationTests {

    /**
     * H2 in MODE=MySQL stores MySQL TEXT/LONGTEXT columns as CHARACTER VARYING (Types.VARCHAR),
     * whereas @Lob defaults to CLOB in stock H2Dialect. Allow CLOB <-> VARCHAR equivalence ONLY
     * so Hibernate validates every table, column name, nullability, and non-LOB type across V1..V4.
     */
    public static class H2MysqlLobCompatDialect extends H2Dialect {
        @Override
        public void contributeTypes(TypeContributions typeContributions, ServiceRegistry serviceRegistry) {
            super.contributeTypes(typeContributions, serviceRegistry);
            DdlTypeRegistry registry = typeContributions.getTypeConfiguration().getDdlTypeRegistry();
            registry.addDescriptor(new DdlTypeImpl(SqlTypes.CLOB, "varchar", this));
            registry.addDescriptor(new DdlTypeImpl(SqlTypes.NCLOB, "varchar", this));
        }

        @Override
        public boolean equivalentTypes(int typeCode1, int typeCode2) {
            if ((typeCode1 == SqlTypes.CLOB || typeCode1 == SqlTypes.NCLOB || typeCode1 == SqlTypes.LONGVARCHAR)
                    && typeCode2 == SqlTypes.VARCHAR) {
                return true;
            }
            if ((typeCode1 == SqlTypes.BLOB || typeCode1 == SqlTypes.LONGVARBINARY)
                    && (typeCode2 == SqlTypes.VARBINARY || typeCode2 == SqlTypes.BLOB || typeCode2 == SqlTypes.LONGVARBINARY)) {
                return true;
            }
            return super.equivalentTypes(typeCode1, typeCode2);
        }
    }

    @Autowired
    private ApplicationContext context;

    @Autowired
    private DataSource dataSource;

    @Test
    void flywayMigrationsValidateCleanlyAgainstAllJpaEntities() throws Exception {
        assertNotNull(context);
        Set<String> tables = new HashSet<>();
        Set<String> scanAnalysisColumns = new HashSet<>();
        Set<String> scanFeedbackColumns = new HashSet<>();
        Set<String> farmColumns = new HashSet<>();
        Set<String> farmerProfileColumns = new HashSet<>();
        Set<String> alertDismissalColumns = new HashSet<>();

        try (Connection conn = dataSource.getConnection()) {
            DatabaseMetaData meta = conn.getMetaData();
            try (ResultSet rs = meta.getTables(null, null, "%", new String[]{"TABLE"})) {
                while (rs.next()) {
                    tables.add(rs.getString("TABLE_NAME").toLowerCase());
                }
            }
            try (ResultSet rs = meta.getColumns(null, null, "%", null)) {
                while (rs.next()) {
                    String tbl = rs.getString("TABLE_NAME").toLowerCase();
                    String col = rs.getString("COLUMN_NAME").toLowerCase();
                    if ("crop_image_analysis".equals(tbl)) {
                        scanAnalysisColumns.add(col);
                    } else if ("scan_feedback".equals(tbl)) {
                        scanFeedbackColumns.add(col);
                    } else if ("farms".equals(tbl)) {
                        farmColumns.add(col);
                    } else if ("farmer_profiles".equals(tbl)) {
                        farmerProfileColumns.add(col);
                    } else if ("alert_dismissals".equals(tbl)) {
                        alertDismissalColumns.add(col);
                    }
                }
            }
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT COUNT(*) FROM \"flyway_schema_history\" WHERE \"success\" = TRUE AND \"version\" IS NOT NULL")) {
                assertTrue(rs.next());
                assertEquals(7, rs.getInt(1), "Expected V1..V7 migrations to be recorded cleanly");
            }
        }

        List<String> expectedTables = List.of(
                "users", "farmer_profiles", "farms", "crops", "soil_information", "irrigation",
                "crop_recommendations", "crop_image_analysis", "scan_feedback", "expert_queries",
                "knowledge_documents", "knowledge_chunks", "assistant_conversations", "assistant_messages",
                "alert_dismissals", "schemes", "msp_prices", "loss_reports", "loss_photos",
                "marketplace_bans", "equipment_listings", "equipment_bookings", "equipment_reports",
                "harvest_pools", "harvest_pool_members"
        );
        for (String expected : expectedTables) {
            assertTrue(tables.contains(expected), "Missing table from Flyway schema: " + expected);
        }

        assertTrue(scanAnalysisColumns.containsAll(List.of(
                "top_predictions_json", "low_confidence", "heatmap_base64", "selected_crop")));
        assertTrue(farmColumns.containsAll(List.of("latitude", "longitude")));
        assertTrue(farmerProfileColumns.contains("low_literacy_mode"));
        assertTrue(alertDismissalColumns.containsAll(List.of("id", "user_id", "alert_key", "dismissed_at", "expires_at")));
        assertTrue(scanFeedbackColumns.containsAll(List.of(
                "id", "analysis_id", "user_id", "is_correct", "actual_disease", "created_at", "updated_at")));
    }
}
