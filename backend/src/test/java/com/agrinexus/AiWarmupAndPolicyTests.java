package com.agrinexus;

import com.agrinexus.config.RateLimitingFilter;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.AiWarmupService;
import com.agrinexus.service.JwtService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.WebApplicationContext;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@TestPropertySource(properties = {
        "JWT_SECRET=TestSecretKeyForMavenBuildsWithSufficientLength32Bytes!",
        "spring.datasource.url=jdbc:h2:mem:phaseatestdb;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "rate-limit.enabled=true",
        "rate-limit.auth.capacity=20",
        "rate-limit.warmup.capacity=2"
})
class AiWarmupAndPolicyTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private RateLimitingFilter rateLimitingFilter;

    @MockitoBean
    private AiWarmupService aiWarmupService;

    private MockMvc mockMvc;
    private String farmerToken;

    @BeforeEach
    void setUp() {
        rateLimitingFilter.clearBuckets();
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        User farmer = userRepository.findByEmail("warmup-farmer@test.com")
                .orElseGet(() -> userRepository.save(
                        new User("Warmup Farmer", "warmup-farmer@test.com", passwordEncoder.encode("legacy"), Role.FARMER)
                ));
        farmerToken = jwtService.generateToken(farmer.getEmail(), farmer.getRole().name());
    }

    @Test
    void warmupRequiresAuthAndReturnsReadyOrWarmingWithRateLimit() throws Exception {
        mockMvc.perform(post("/api/ai/warmup"))
                .andExpect(status().isUnauthorized());

        when(aiWarmupService.triggerWarmup()).thenReturn("warming", "ready");

        mockMvc.perform(post("/api/ai/warmup")
                        .header("X-Forwarded-For", "198.51.100.77")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("warming"));

        mockMvc.perform(post("/api/ai/warmup")
                        .header("X-Forwarded-For", "198.51.100.77")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("ready"));

        mockMvc.perform(post("/api/ai/warmup")
                        .header("X-Forwarded-For", "198.51.100.77")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.status").value(429));
    }

    @Test
    void warmupServiceHandlesReadyNon2xxUnreachableAndTimeoutCleanly() throws Exception {
        HttpServer healthyServer = HttpServer.create(new InetSocketAddress(0), 0);
        healthyServer.createContext("/health", exchange -> {
            byte[] body = "{\"status\":\"healthy\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(body);
            }
        });
        healthyServer.start();
        try {
            AiWarmupService readySvc = new AiWarmupService(
                    RestClient.builder(),
                    "http://127.0.0.1:" + healthyServer.getAddress().getPort(),
                    3000,
                    2500
            );
            assertEquals("ready", readySvc.triggerWarmup());
        } finally {
            healthyServer.stop(0);
        }

        HttpServer sleepingServer = HttpServer.create(new InetSocketAddress(0), 0);
        sleepingServer.createContext("/health", exchange -> {
            try {
                Thread.sleep(700);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            exchange.sendResponseHeaders(503, 0);
            exchange.close();
        });
        sleepingServer.start();
        try {
            AiWarmupService warmingSvc = new AiWarmupService(
                    RestClient.builder(),
                    "http://127.0.0.1:" + sleepingServer.getAddress().getPort(),
                    250,
                    150
            );
            assertEquals("warming", warmingSvc.triggerWarmup());
        } finally {
            sleepingServer.stop(0);
        }

        int unusedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            unusedPort = socket.getLocalPort();
        }
        AiWarmupService unreachableSvc = new AiWarmupService(
                RestClient.builder(),
                "http://127.0.0.1:" + unusedPort,
                300,
                200
        );
        assertEquals("warming", unreachableSvc.triggerWarmup());
    }

    @Test
    void registrationPasswordPolicyEnforcesEightCharsWithLetterAndDigitWhileExistingUsersCanLogin() throws Exception {
        for (String weakPassword : new String[]{"abc123", "onlyletters", "12345678"}) {
            String payload = String.format(
                    "{\"name\":\"Weak User\",\"email\":\"weak-%s@test.com\",\"password\":\"%s\"}",
                    weakPassword, weakPassword
            );
            mockMvc.perform(post("/api/auth/register")
                            .header("X-Forwarded-For", "198.51.100.88")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.details.password").exists());
        }

        mockMvc.perform(post("/api/auth/register")
                        .header("X-Forwarded-For", "198.51.100.88")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Strong Farmer\",\"email\":\"strong-farmer@test.com\",\"password\":\"Farmer12\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("FARMER"))
                .andExpect(jsonPath("$.token").isNotEmpty());

        // Legacy account with short password seeded prior to policy change can still authenticate
        mockMvc.perform(post("/api/auth/login")
                        .header("X-Forwarded-For", "198.51.100.88")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"warmup-farmer@test.com\",\"password\":\"legacy\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }
}
