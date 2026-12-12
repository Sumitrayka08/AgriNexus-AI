package com.agrinexus;

import com.agrinexus.entity.CropImageAnalysis;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.repository.CropImageAnalysisRepository;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@TestPropertySource(properties = {
        "JWT_SECRET=TestSecretKeyForMavenBuildsWithSufficientLength32Bytes!",
        "spring.datasource.url=jdbc:h2:mem:historyanalyticsdb;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
class HistoryFilterAndAnalyticsTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CropImageAnalysisRepository analysisRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private MockMvc mockMvc;
    private String farmerToken;
    private String otherFarmerToken;
    private String adminToken;
    private Long tomatoScanId;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        analysisRepository.deleteAll();
        userRepository.deleteAll();

        User farmer = userRepository.save(new User("Hist Farmer", "hist-farmer@test.com", passwordEncoder.encode("REDACTED"), Role.FARMER));
        User other = userRepository.save(new User("Other Farmer", "other-farmer@test.com", passwordEncoder.encode("REDACTED"), Role.FARMER));
        User admin = userRepository.save(new User("Hist Admin", "hist-admin@test.com", passwordEncoder.encode("REDACTED"), Role.ADMIN));

        farmerToken = jwtService.generateToken(farmer.getEmail(), farmer.getRole().name());
        otherFarmerToken = jwtService.generateToken(other.getEmail(), other.getRole().name());
        adminToken = jwtService.generateToken(admin.getEmail(), admin.getRole().name());

        CropImageAnalysis tomato = new CropImageAnalysis(farmer, "scan1.jpg", "Tomato___Early_blight", 88.0, "Remove leaves");
        tomato.setCreatedAt(LocalDateTime.of(2026, 12, 10, 10, 0));
        tomatoScanId = analysisRepository.save(tomato).getId();

        CropImageAnalysis corn = new CropImageAnalysis(farmer, "scan2.jpg", "Corn_(maize)___Common_rust_", 91.5, "Apply fungicide");
        corn.setCreatedAt(LocalDateTime.of(2026, 12, 12, 14, 0));
        analysisRepository.save(corn);
    }

    @Test
    void historySupportsCropDiseaseDateFiltersAndSummaryAndPdfDownload() throws Exception {
        mockMvc.perform(get("/api/crop-image/history")
                        .param("crop", "Tomato")
                        .param("from", "2026-12-09")
                        .param("to", "2026-12-11")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].disease").value("Tomato___Early_blight"));

        mockMvc.perform(get("/api/crop-image/history/summary")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAnalyses").value(2))
                .andExpect(jsonPath("$.diseaseFrequency.length()").value(2))
                .andExpect(jsonPath("$.confidenceTrend.length()").value(2));

        MvcResult pdfResult = mockMvc.perform(get("/api/crop-image/" + tomatoScanId + "/report")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        assertTrue(pdfResult.getResponse().getContentAsByteArray().length > 500);

        mockMvc.perform(get("/api/crop-image/" + tomatoScanId + "/report")
                        .header("Authorization", "Bearer " + otherFarmerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminAnalyticsIncludesUsersByRoleAnalysesPerDayAndTopDiseases() throws Exception {
        mockMvc.perform(get("/api/admin/analytics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usersByRole.length()").value(3))
                .andExpect(jsonPath("$.analysesPerDay.length()").value(2))
                .andExpect(jsonPath("$.topDiseases.length()").value(2));
    }
}
