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
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@TestPropertySource(properties = {
        "JWT_SECRET=TestSecretKeyForMavenBuildsWithSufficientLength32Bytes!",
        "spring.datasource.url=jdbc:h2:mem:i18ntestdb;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
class LocalizationServiceTests {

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

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        analysisRepository.deleteAll();

        User farmer = userRepository.findByEmail("i18n-farmer@test.com")
                .orElseGet(() -> userRepository.save(new User("I18n Farmer", "i18n-farmer@test.com", passwordEncoder.encode("REDACTED"), Role.FARMER)));
        farmerToken = jwtService.generateToken(farmer.getEmail(), farmer.getRole().name());

        CropImageAnalysis analysis = new CropImageAnalysis(farmer, "leaf.png", "Tomato___Early_blight", 89.0, "Remove affected leaves");
        analysis.setCreatedAt(LocalDateTime.now());
        analysisRepository.save(analysis);
    }

    @Test
    void recommendationRespondsInHindiAndTeluguViaHeaderOrLangParam() throws Exception {
        String payload = """
                {
                  "soilType":"Alluvial",
                  "ph":6.5,
                  "nitrogen":90,
                  "phosphorus":45,
                  "potassium":45,
                  "temperature":28,
                  "humidity":82,
                  "rainfall":220
                }
                """;

        mockMvc.perform(post("/api/recommendations")
                        .header("Authorization", "Bearer " + farmerToken)
                        .header("Accept-Language", "hi-IN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendedCrop").value(containsString("धान")))
                .andExpect(jsonPath("$.reason").value(containsString("अनुशंसित फसल")));

        mockMvc.perform(post("/api/recommendations?lang=te")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recommendedCrop").value("వరి"))
                .andExpect(jsonPath("$.reason").value(containsString("సిఫార్సు చేసిన పంట")));
    }

    @Test
    void historyRemediesAreLocalizedInHindiAndTelugu() throws Exception {
        mockMvc.perform(get("/api/crop-image/history?lang=hi")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].recommendation").value(containsString("अर्ली ब्लाइट")));

        mockMvc.perform(get("/api/crop-image/history")
                        .header("Authorization", "Bearer " + farmerToken)
                        .header("Accept-Language", "te"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].recommendation").value(containsString("ఎర్లీ బ్లైట్")));
    }
}
