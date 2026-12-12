package com.agrinexus;

import com.agrinexus.entity.ExpertQuery;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.repository.ExpertQueryRepository;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@TestPropertySource(properties = {
    "JWT_SECRET=TestSecretKeyForMavenBuildsWithSufficientLength32Bytes!",
    "spring.datasource.url=jdbc:h2:mem:rbactestdb;DB_CLOSE_DELAY=-1;MODE=MySQL",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
    "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class SecurityRbacTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ExpertQueryRepository expertQueryRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private MockMvc mockMvc;
    private String farmerToken;
    private String expertToken;
    private String adminToken;
    private Long farmer2Id;
    private Long ownQueryId;
    private Long otherFarmerQueryId;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        User farmer1 = userRepository.findByEmail("rbac-farmer1@test.com")
                .orElseGet(() -> userRepository.save(new User("Farmer One", "rbac-farmer1@test.com", passwordEncoder.encode("REDACTED"), Role.FARMER)));
        User farmer2 = userRepository.findByEmail("rbac-farmer2@test.com")
                .orElseGet(() -> userRepository.save(new User("Farmer Two", "rbac-farmer2@test.com", passwordEncoder.encode("REDACTED"), Role.FARMER)));
        User expert = userRepository.findByEmail("rbac-expert@test.com")
                .orElseGet(() -> userRepository.save(new User("Expert One", "rbac-expert@test.com", passwordEncoder.encode("REDACTED"), Role.EXPERT)));
        User admin = userRepository.findByEmail("rbac-admin@test.com")
                .orElseGet(() -> userRepository.save(new User("Admin One", "rbac-admin@test.com", passwordEncoder.encode("REDACTED"), Role.ADMIN)));

        farmer2Id = farmer2.getId();
        farmerToken = jwtService.generateToken(farmer1.getEmail(), farmer1.getRole().name());
        expertToken = jwtService.generateToken(expert.getEmail(), expert.getRole().name());
        adminToken = jwtService.generateToken(admin.getEmail(), admin.getRole().name());

        if (expertQueryRepository.findByFarmerOrderByCreatedAtDesc(farmer1).isEmpty()) {
            ownQueryId = expertQueryRepository.save(new ExpertQuery(farmer1, "Farmer 1 question")).getId();
        } else {
            ownQueryId = expertQueryRepository.findByFarmerOrderByCreatedAtDesc(farmer1).get(0).getId();
        }

        if (expertQueryRepository.findByFarmerOrderByCreatedAtDesc(farmer2).isEmpty()) {
            otherFarmerQueryId = expertQueryRepository.save(new ExpertQuery(farmer2, "Farmer 2 question")).getId();
        } else {
            otherFarmerQueryId = expertQueryRepository.findByFarmerOrderByCreatedAtDesc(farmer2).get(0).getId();
        }
    }

    @Test
    void healthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void unauthenticatedRequestsReturnJson401() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    void adminEndpointsDenyFarmerAndExpertAndAllowAdmin() throws Exception {
        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"));

        mockMvc.perform(get("/api/admin/analytics")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/knowledge")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/admin/users/" + farmer2Id + "/role")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + expertToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/admin/analytics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/admin/knowledge")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void farmerCanSubmitAndReadOwnExpertQueriesButGets403OnOthersAndExpertEndpoints() throws Exception {
        mockMvc.perform(post("/api/expert/queries")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"How to treat early blight?\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/expert/queries/my")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/expert/queries/" + ownQueryId)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/expert/queries/" + otherFarmerQueryId)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/expert/queries")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/expert/queries/available")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/expert/queries/" + ownQueryId + "/respond")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"response\":\"Unauthorized\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/expert/queries/" + ownQueryId + "/status")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void expertAndAdminSucceedOnExpertEndpoints() throws Exception {
        mockMvc.perform(get("/api/expert/queries")
                        .header("Authorization", "Bearer " + expertToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/expert/queries/available")
                        .header("Authorization", "Bearer " + expertToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/expert/queries/" + ownQueryId)
                        .header("Authorization", "Bearer " + expertToken))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/expert/queries/" + ownQueryId + "/respond")
                        .header("Authorization", "Bearer " + expertToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"response\":\"Apply copper oxychloride.\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/expert/queries/available")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/expert/queries/" + ownQueryId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isOk());
    }
}
