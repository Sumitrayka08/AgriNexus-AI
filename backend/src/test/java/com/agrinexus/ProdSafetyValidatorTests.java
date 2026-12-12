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
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        ProdSafetyValidator validator = new ProdSafetyValidator(env, "too-short-secret", VALID_MYSQL_URL, "validate");

        IllegalStateException ex = assertThrows(IllegalStateException.class, validator::validateProductionConfiguration);
        assertTrue(ex.getMessage().contains("JWT_SECRET"));
    }

    @Test
    void rejectsBlankDbUrlInProd() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        ProdSafetyValidator validator = new ProdSafetyValidator(env, VALID_JWT, "   ", "validate");

        IllegalStateException ex = assertThrows(IllegalStateException.class, validator::validateProductionConfiguration);
        assertTrue(ex.getMessage().contains("DB_URL"));
    }

    @Test
    void rejectsDestructiveDdlAutoInProd() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");

        for (String badMode : new String[]{"create", "create-drop", "CREATE"}) {
            ProdSafetyValidator validator = new ProdSafetyValidator(env, VALID_JWT, VALID_MYSQL_URL, badMode);
            IllegalStateException ex = assertThrows(IllegalStateException.class, validator::validateProductionConfiguration);
            assertTrue(ex.getMessage().contains("ddl-auto"));
        }
    }

    @Test
    void passesWhenValidProdConfigProvided() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        ProdSafetyValidator validator = new ProdSafetyValidator(env, VALID_JWT, VALID_MYSQL_URL, "validate");

        assertDoesNotThrow(validator::validateProductionConfiguration);
    }
}
