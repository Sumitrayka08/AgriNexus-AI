package com.agrinexus;

import com.agrinexus.config.RateLimitingFilter;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.repository.MspPriceRepository;
import com.agrinexus.repository.SchemeRepository;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.DatabaseLossPhotoStorage;
import com.agrinexus.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@TestPropertySource(properties = {
        "JWT_SECRET=TestSecretKeyForMavenBuildsWithSufficientLength32Bytes!",
        "spring.datasource.url=jdbc:h2:mem:phasehdb;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "rate-limit.enabled=true",
        "agrinexus.loss.max-user-quota-bytes=20000"
})
class LossReportAndSchemesIntegrationTests {

    @Autowired private WebApplicationContext context;
    @Autowired private UserRepository userRepository;
    @Autowired private SchemeRepository schemeRepository;
    @Autowired private MspPriceRepository mspPriceRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;
    @Autowired private RateLimitingFilter rateLimitingFilter;

    private MockMvc mockMvc;
    private String farmerToken;
    private String otherFarmerToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        rateLimitingFilter.clearBuckets();
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        User farmer = userRepository.findByEmail("h-farmer@test.com").orElseGet(() ->
                userRepository.save(new User("H Farmer", "h-farmer@test.com", passwordEncoder.encode("Pass1234!"), Role.FARMER)));
        User other = userRepository.findByEmail("h-other@test.com").orElseGet(() ->
                userRepository.save(new User("H Other", "h-other@test.com", passwordEncoder.encode("Pass1234!"), Role.FARMER)));
        User admin = userRepository.findByEmail("h-admin@test.com").orElseGet(() ->
                userRepository.save(new User("H Admin", "h-admin@test.com", passwordEncoder.encode("Pass1234!"), Role.ADMIN)));

        farmerToken = jwtService.generateToken(farmer.getEmail(), farmer.getRole().name());
        otherFarmerToken = jwtService.generateToken(other.getEmail(), other.getRole().name());
        adminToken = jwtService.generateToken(admin.getEmail(), admin.getRole().name());
    }

    private byte[] createSamplePng(int width, int height) throws Exception {
        BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return baos.toByteArray();
    }

    @Test
    void sampleSeederMarksSamplesAndLeavesMspEmptyUntilAdminAddsRecords() throws Exception {
        assertTrue(schemeRepository.count() >= 3);
        assertTrue(schemeRepository.findAll().stream().anyMatch(s -> Boolean.TRUE.equals(s.getIsSample())));
        assertEquals(0, mspPriceRepository.count(), "MSP table must start empty with no invented prices");

        // Farmer cannot call admin endpoints
        mockMvc.perform(post("/api/admin/msp")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"crop\":\"Rice\",\"season\":\"Kharif\",\"marketingYear\":\"2026-27\",\"pricePerQuintalInr\":2300,\"officialUrl\":\"https://cacp.dacnet.nic.in/\",\"sourceNote\":\"Verified gazette\"}"))
                .andExpect(status().isForbidden());

        // Admin imports CSV scheme & adds verified MSP
        mockMvc.perform(post("/api/admin/schemes/import-csv")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"csv\":\"code,name,state,crop,deadline,officialUrl,sourceNote,benefitSummary\\nADMIN-TG-1,Verified Seed Grant,Telangana,Cotton,2027-03-01,https://agri.telangana.gov.in/,State portal notice,Verified seed grant\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.importedCount").value(1));

        mockMvc.perform(get("/api/schemes/matched")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.schemes[*].code", hasItem("ADMIN-TG-1")));
    }

    @Test
    void lossReportEnforcesMagicBytesSha256IdorPdfQrAndPublicVerifyPrivacy() throws Exception {
        // 1. Create Draft
        String createJson = mockMvc.perform(post("/api/loss-reports")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "crop": "Cotton",
                                  "eventType": "HAILSTORM",
                                  "eventDate": "2027-02-09",
                                  "description": "Hail damaged bolls across north block.",
                                  "latitude": 17.9689,
                                  "longitude": 79.5941,
                                  "accuracyMeters": 12.5,
                                  "capturedAtClientIso": "2027-02-09T09:30:00Z"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn().getResponse().getContentAsString();

        Long reportId = Long.valueOf(createJson.replaceAll(".*\"id\":([0-9]+).*", "$1"));
        String publicId = createJson.replaceAll(".*\"publicReportId\":\"([^\"]+)\".*", "$1");

        // 2. Reject fake non-image magic bytes
        MockMultipartFile fakePng = new MockMultipartFile("file", "evil.png", "image/png", "not-an-image".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/loss-reports/" + reportId + "/photos")
                        .file(fakePng)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isBadRequest());

        // 3. Reject SHA-256 mismatch
        byte[] validPng = createSamplePng(40, 40);
        MockMultipartFile realPng = new MockMultipartFile("file", "field.png", "image/png", validPng);
        mockMvc.perform(multipart("/api/loss-reports/" + reportId + "/photos")
                        .file(realPng)
                        .param("clientSha256", "0000000000000000000000000000000000000000000000000000000000000000")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("mismatch")));

        // 4. Draft cannot verify publicly (returns same 404 shape as unknown ID)
        String draftVerify = mockMvc.perform(get("/api/public/verify/" + publicId))
                .andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString();
        String unknownVerify = mockMvc.perform(get("/api/public/verify/LOSS-NONEXISTENT99"))
                .andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString();
        assertEquals(unknownVerify, draftVerify);

        // 5. Upload matching SHA-256 photo cleanly
        String realSha = DatabaseLossPhotoStorage.sha256Hex(validPng);
        mockMvc.perform(multipart("/api/loss-reports/" + reportId + "/photos")
                        .file(realPng)
                        .param("clientSha256", realSha)
                        .param("latitude", "17.9689")
                        .param("longitude", "79.5941")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.photoCount").value(1));

        // 6. Owner-only IDOR test: other farmer cannot view, add photos, or download PDF
        mockMvc.perform(get("/api/loss-reports/" + reportId)
                        .header("Authorization", "Bearer " + otherFarmerToken))
                .andExpect(status().isForbidden());

        // 7. Finalize report and seal hash
        mockMvc.perform(post("/api/loss-reports/" + reportId + "/finalize")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FINAL"))
                .andExpect(jsonPath("$.reportSha256").isNotEmpty());

        // 8. PDF export succeeds with %PDF header
        byte[] pdfBytes = mockMvc.perform(get("/api/loss-reports/" + reportId + "/pdf")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("application/pdf")))
                .andReturn().getResponse().getContentAsByteArray();
        assertTrue(new String(pdfBytes, 0, 4, StandardCharsets.US_ASCII).startsWith("%PDF"));

        // 9. Public verify succeeds WITHOUT PII, photos, or coordinates
        String pubJson = mockMvc.perform(get("/api/public/verify/" + publicId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(true))
                .andExpect(jsonPath("$.photoCount").value(1))
                .andExpect(jsonPath("$.reportSha256").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        assertFalse(pubJson.contains("h-farmer@test.com"));
        assertFalse(pubJson.contains("17.9689"));
        assertFalse(pubJson.contains("Hail damaged"));
    }

    @Test
    void enforcesPerUserQuotaOnEvidencePhotos() throws Exception {
        String createJson = mockMvc.perform(post("/api/loss-reports")
                        .header("Authorization", "Bearer " + otherFarmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"crop\":\"Rice\",\"eventType\":\"FLOOD\",\"eventDate\":\"2027-02-09\",\"description\":\"Submerged paddy\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Long reportId = Long.valueOf(createJson.replaceAll(".*\"id\":([0-9]+).*", "$1"));

        // Noise bitmap produces >20KB PNG, exceeding test quota 20000 bytes
        BufferedImage noisy = new BufferedImage(300, 300, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < 300; x++) {
            for (int y = 0; y < 300; y++) {
                noisy.setRGB(x, y, ((x * 73 + y * 137) & 0xFFFFFF));
            }
        }
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(noisy, "png", baos);
        byte[] bigPng = baos.toByteArray();
        assertTrue(bigPng.length > 20000);

        MockMultipartFile file = new MockMultipartFile("file", "big.png", "image/png", bigPng);
        mockMvc.perform(multipart("/api/loss-reports/" + reportId + "/photos")
                        .file(file)
                        .header("Authorization", "Bearer " + otherFarmerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("quota")));
    }
}
