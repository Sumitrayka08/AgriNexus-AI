package com.agrinexus;

import com.agrinexus.config.RequestCorrelationFilter;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@TestPropertySource(properties = {
    "JWT_SECRET=TestSecretKeyForMavenBuildsWithSufficientLength32Bytes!",
    "spring.datasource.url=jdbc:h2:mem:actuatortestdb;DB_CLOSE_DELAY=-1;MODE=MySQL",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
    "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
    "spring.jpa.hibernate.ddl-auto=none",
    "spring.flyway.enabled=true"
})
class ActuatorAndCorrelationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private RequestCorrelationFilter requestCorrelationFilter;

    private MockMvc mockMvc;
    private String farmerToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(requestCorrelationFilter)
                .apply(springSecurity())
                .build();

        User farmer = userRepository.findByEmail("act-farmer@test.com")
                .orElseGet(() -> userRepository.save(new User("Act Farmer", "act-farmer@test.com", passwordEncoder.encode("REDACTED"), Role.FARMER)));
        User admin = userRepository.findByEmail("act-admin@test.com")
                .orElseGet(() -> userRepository.save(new User("Act Admin", "act-admin@test.com", passwordEncoder.encode("REDACTED"), Role.ADMIN)));

        farmerToken = jwtService.generateToken(farmer.getEmail(), farmer.getRole().name());
        adminToken = jwtService.generateToken(admin.getEmail(), admin.getRole().name());
    }

    @Test
    void actuatorHealthIsPublicAndReturnsCorrelationHeader() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(header().string("X-Request-Id", notNullValue()));

        mockMvc.perform(get("/actuator/health").header("X-Request-Id", "req-trace-123"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Request-Id", "req-trace-123"));
    }

    @Test
    void actuatorInfoAndMetricsRequireAdmin() throws Exception {
        mockMvc.perform(get("/actuator/info"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/actuator/info")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/actuator/info")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.app.name").value("AgriNexus AI Backend"));

        mockMvc.perform(get("/actuator/metrics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }
}
