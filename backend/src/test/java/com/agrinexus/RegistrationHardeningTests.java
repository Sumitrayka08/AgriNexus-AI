package com.agrinexus;

import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.repository.FarmerProfileRepository;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.AdminService;
import com.agrinexus.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@TestPropertySource(properties = {
        "JWT_SECRET=TestSecretKeyForMavenBuildsWithSufficientLength32Bytes!",
        "spring.datasource.url=jdbc:h2:mem:reghardeningtestdb;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class RegistrationHardeningTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FarmerProfileRepository farmerProfileRepository;

    @Autowired
    private AdminService adminService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void publicRegistrationAlwaysCreatesFarmerRegardlessOfRequestedRole() throws Exception {
        List<Map.Entry<String, String>> cases = List.of(
                Map.entry("reg-expert@test.com", "EXPERT"),
                Map.entry("reg-admin@test.com", "ADMIN"),
                Map.entry("reg-role-admin@test.com", "ROLE_ADMIN"),
                Map.entry("reg-invalid@test.com", "SUPERUSER")
        );

        for (Map.Entry<String, String> entry : cases) {
            String email = entry.getKey();
            String requestedRole = entry.getValue();
            String payload = String.format(
                    "{\"name\":\"Test User\",\"email\":\"%s\",\"password\":\"SamplePass123!\",\"role\":\"%s\"}",
                    email, requestedRole
            );

            MvcResult result = mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.user.role").value("FARMER"))
                    .andExpect(jsonPath("$.token").isNotEmpty())
                    .andReturn();

            String responseJson = result.getResponse().getContentAsString();
            String token = responseJson.replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");
            assertEquals("FARMER", jwtService.extractRole(token));

            User saved = userRepository.findByEmail(email).orElseThrow();
            assertEquals(Role.FARMER, saved.getRole());
            assertTrue(farmerProfileRepository.existsByUser(saved), "FarmerProfile should be auto-created");

            mockMvc.perform(get("/api/expert/queries/available")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void farmerCannotCallAdminRoleEndpointAndPromotedExpertGainsExpertAccess() throws Exception {
        User admin = ensureUser("hardening-admin@test.com", "Admin User", Role.ADMIN);
        User farmer = ensureUser("hardening-farmer@test.com", "Farmer User", Role.FARMER);

        String farmerToken = jwtService.generateToken(farmer.getEmail(), farmer.getRole().name());
        String adminToken = jwtService.generateToken(admin.getEmail(), admin.getRole().name());

        mockMvc.perform(put("/api/admin/users/" + farmer.getId() + "/role")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"EXPERT\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/expert/queries/available")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/admin/users/" + farmer.getId() + "/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"EXPERT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("EXPERT"));

        User updated = userRepository.findById(farmer.getId()).orElseThrow();
        assertEquals(Role.EXPERT, updated.getRole());

        MvcResult loginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"hardening-farmer@test.com\",\"password\":\"SamplePass123!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("EXPERT"))
                .andReturn();

        String newToken = loginRes.getResponse().getContentAsString()
                .replaceAll(".*\"token\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(get("/api/expert/queries/available")
                        .header("Authorization", "Bearer " + newToken))
                .andExpect(status().isOk());
    }

    @Test
    void lastAdminAndSelfAdminCannotBeDemoted() throws Exception {
        List<User> existingAdmins = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.ADMIN)
                .toList();
        User soleAdmin = existingAdmins.isEmpty()
                ? ensureUser("sole-admin@test.com", "Sole Admin", Role.ADMIN)
                : existingAdmins.get(0);

        // Ensure exactly one admin exists for the last-admin check
        for (int i = 1; i < existingAdmins.size(); i++) {
            User extra = existingAdmins.get(i);
            extra.setRole(Role.FARMER);
            userRepository.save(extra);
        }

        String adminToken = jwtService.generateToken(soleAdmin.getEmail(), soleAdmin.getRole().name());

        mockMvc.perform(put("/api/admin/users/" + soleAdmin.getId() + "/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"FARMER\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Administrators cannot demote their own account"));

        IllegalArgumentException lastAdminEx = assertThrows(IllegalArgumentException.class,
                () -> adminService.updateUserRole(soleAdmin.getId(), Role.EXPERT));
        assertTrue(lastAdminEx.getMessage().contains("last remaining administrator"));

        User reloaded = userRepository.findById(soleAdmin.getId()).orElseThrow();
        assertEquals(Role.ADMIN, reloaded.getRole());
    }

    private User ensureUser(String email, String name, Role role) {
        return userRepository.findByEmail(email)
                .orElseGet(() -> userRepository.save(
                        new User(name, email, passwordEncoder.encode("SamplePass123!"), role)
                ));
    }
}
