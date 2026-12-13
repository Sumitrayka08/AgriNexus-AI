package com.agrinexus;

import com.agrinexus.config.RateLimitingFilter;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.repository.FarmRepository;
import com.agrinexus.repository.FarmerProfileRepository;
import com.agrinexus.repository.KnowledgeDocumentRepository;
import com.agrinexus.repository.UserRepository;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import javax.sql.DataSource;

import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = {AgrinexusBackendApplication.class, ProdProfileSafetyTests.InMemorySqlStubConfig.class})
@ActiveProfiles("prod")
@TestPropertySource(properties = {
        "spring.main.allow-bean-definition-overriding=true",
        "JWT_SECRET=ProductionValidJwtSecretKeyWithOver32Chars!",
        "DB_URL=jdbc:mysql://aiven-test.invalid:3306/agrinexus_db?sslMode=REQUIRED",
        "DB_USERNAME=avnadmin",
        "DB_PASSWORD=placeholder-pass",
        "ADMIN_PASSWORD=ProdAdminSecretREDACTED",
        "EXPERT_PASSWORD=ShouldNotBeSeededInProd123!",
        "FARMER_PASSWORD=ShouldNotBeSeededInProd123!",
        "SPRING_JPA_HIBERNATE_DDL_AUTO=none",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class ProdProfileSafetyTests {

    @TestConfiguration
    static class InMemorySqlStubConfig {
        @Bean(name = "dataSource")
        @Primary
        public DataSource dataSource() {
            JdbcDataSource ds = new JdbcDataSource();
            ds.setURL("jdbc:h2:mem:prodsafetytestdb;DB_CLOSE_DELAY=-1;MODE=MySQL");
            ds.setUser("sa");
            ds.setPassword("");
            return ds;
        }
    }

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private Environment environment;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FarmRepository farmRepository;

    @Autowired
    private FarmerProfileRepository farmerProfileRepository;

    @Autowired
    private KnowledgeDocumentRepository knowledgeDocumentRepository;

    @Autowired
    private RateLimitingFilter rateLimitingFilter;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        rateLimitingFilter.clearBuckets();
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @AfterEach
    void tearDown() {
        rateLimitingFilter.clearBuckets();
    }

    @Test
    void demoUsersAndSampleDataAreAbsentWhileAdminAndRagExistInProd() {
        User admin = userRepository.findByEmail("admin@agrinexus.com").orElse(null);
        assertNotNull(admin, "Admin should be seeded when ADMIN_PASSWORD is provided in prod");
        assertEquals(Role.ADMIN, admin.getRole());

        assertFalse(userRepository.existsByEmail("expert@agrinexus.com"),
                "Demo expert user must NOT be seeded in prod profile");
        assertFalse(userRepository.existsByEmail("farmer@agrinexus.com"),
                "Demo farmer user must NOT be seeded in prod profile");
        assertEquals(0, farmRepository.count(),
                "DevSampleDataSeeder sample farms must NOT be seeded in prod profile");
        assertTrue(knowledgeDocumentRepository.count() > 0,
                "RAG knowledge documents should still be seeded in prod profile");
    }

    @Test
    void rateLimitingIsEnabledByDefaultInProdAndReturns429() throws Exception {
        assertTrue(Boolean.TRUE.equals(environment.getProperty("rate-limit.enabled", Boolean.class)),
                "rate-limit.enabled must default to true in prod");

        String payload = "{\"email\":\"unknown@test.com\",\"password\":\"wrongpass123\"}";
        String clientIp = "198.51.100.42";

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .header("X-Forwarded-For", clientIp)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isBadRequest())
                    .andExpect(header().exists("X-RateLimit-Remaining"));
        }

        mockMvc.perform(post("/api/auth/login")
                        .header("X-Forwarded-For", clientIp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("Retry-After", notNullValue()))
                .andExpect(jsonPath("$.status").value(429));
    }

    @Test
    void swaggerAndOpenApiDocsAreDisabledByDefaultInProd() throws Exception {
        assertFalse(Boolean.TRUE.equals(environment.getProperty("springdoc.api-docs.enabled", Boolean.class)));
        assertFalse(Boolean.TRUE.equals(environment.getProperty("springdoc.swagger-ui.enabled", Boolean.class)));

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isNotFound());
    }

    @Test
    void allowedCorsOriginPassesPreflightAndUnknownOriginIsRejectedInProd() throws Exception {
        mockMvc.perform(options("/api/auth/login")
                        .header("Origin", "https://agrinexus-ai-frontend.vercel.app")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type,authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://agrinexus-ai-frontend.vercel.app"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));

        mockMvc.perform(options("/api/auth/login")
                        .header("Origin", "https://unknown-origin.example.com")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type,authorization"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void publicRegistrationWithPrivilegedOrInvalidRolesCreatesFarmerInProd() throws Exception {
        for (String requestedRole : new String[]{"EXPERT", "ADMIN", "ROLE_ADMIN", "INVALID"}) {
            rateLimitingFilter.clearBuckets();
            String email = "prod-reg-" + requestedRole.toLowerCase() + "@test.com";
            String payload = String.format(
                    "{\"name\":\"Prod Farmer\",\"email\":\"%s\",\"password\":\"SamplePass123!\",\"role\":\"%s\"}",
                    email, requestedRole
            );

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.user.role").value("FARMER"))
                    .andExpect(jsonPath("$.token").isNotEmpty());

            User saved = userRepository.findByEmail(email).orElseThrow();
            assertEquals(Role.FARMER, saved.getRole());
            assertTrue(farmerProfileRepository.existsByUser(saved));
        }
    }
}
