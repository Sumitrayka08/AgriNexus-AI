package com.agrinexus;

import com.agrinexus.config.ProdSafetyValidator;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.*;

class ProdSafetyValidatorTests {

    private static final String VALID_JWT = "ProductionValidJwtSecretKeyWithOver32Chars!";
    private static final String VALID_MYSQL_URL = "jdbc:mysql://db.example.com:3306/agrinexus_db?sslMode=REQUIRED";

    @Test
    void rejectsShortJwtSecretInProd() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("jwt.secret", "too-short-secret")
                .withProperty("spring.datasource.url", VALID_MYSQL_URL)
                .withProperty("spring.jpa.hibernate.ddl-auto", "validate");
        env.setActiveProfiles("prod");

        ProdSafetyValidator validator = new ProdSafetyValidator();
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> validator.validateProductionConfiguration(env));
        assertTrue(ex.getMessage().contains("JWT_SECRET"));
    }

    @Test
    void rejectsBlankDbUrlInProd() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("jwt.secret", VALID_JWT)
                .withProperty("spring.datasource.url", "   ")
                .withProperty("spring.jpa.hibernate.ddl-auto", "validate");
        env.setActiveProfiles("prod");

        ProdSafetyValidator validator = new ProdSafetyValidator();
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> validator.validateProductionConfiguration(env));
        assertTrue(ex.getMessage().contains("DB_URL"));
    }

    @Test
    void rejectsDestructiveDdlAutoInProd() {
        for (String badMode : new String[]{"create", "create-drop", "CREATE"}) {
            MockEnvironment env = new MockEnvironment()
                    .withProperty("jwt.secret", VALID_JWT)
                    .withProperty("spring.datasource.url", VALID_MYSQL_URL)
                    .withProperty("spring.jpa.hibernate.ddl-auto", badMode);
            env.setActiveProfiles("prod");

            ProdSafetyValidator validator = new ProdSafetyValidator();
            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> validator.validateProductionConfiguration(env));
            assertTrue(ex.getMessage().contains("ddl-auto"));
        }
    }

    @Test
    void passesWhenValidProdConfigProvided() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("jwt.secret", VALID_JWT)
                .withProperty("spring.datasource.url", VALID_MYSQL_URL)
                .withProperty("spring.jpa.hibernate.ddl-auto", "validate");
        env.setActiveProfiles("prod");

        ProdSafetyValidator validator = new ProdSafetyValidator();
        assertDoesNotThrow(() -> validator.validateProductionConfiguration(env));
    }
}
