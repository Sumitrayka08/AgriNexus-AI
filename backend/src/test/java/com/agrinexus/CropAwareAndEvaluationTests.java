package com.agrinexus;

import com.agrinexus.dto.ScanFeedbackRequest;
import com.agrinexus.entity.CropImageAnalysis;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.repository.CropImageAnalysisRepository;
import com.agrinexus.repository.ScanFeedbackRepository;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.CropCatalogService;
import com.agrinexus.service.CropImageAnalysisService;
import com.agrinexus.service.JwtService;
import com.agrinexus.service.PdfReportService;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@TestPropertySource(properties = {
        "JWT_SECRET=TestSecretKeyForMavenBuildsWithSufficientLength32Bytes!",
        "spring.datasource.url=jdbc:h2:mem:phasebtestdb;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "ai.eval.report-path=target/non-existent-eval-report.json"
})
class CropAwareAndEvaluationTests {

    @TempDir
    Path tempDir;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CropImageAnalysisRepository analysisRepository;

    @Autowired
    private ScanFeedbackRepository scanFeedbackRepository;

    @Autowired
    private PdfReportService pdfReportService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private MockMvc mockMvc;
    private User ownerFarmer;
    private User otherFarmer;
    private User admin;
    private String ownerToken;
    private String otherToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        ownerFarmer = userRepository.findByEmail("crop-owner@test.com")
                .orElseGet(() -> userRepository.save(new User("Owner Farmer", "crop-owner@test.com", passwordEncoder.encode("TestPass123"), Role.FARMER)));
        otherFarmer = userRepository.findByEmail("crop-other@test.com")
                .orElseGet(() -> userRepository.save(new User("Other Farmer", "crop-other@test.com", passwordEncoder.encode("TestPass123"), Role.FARMER)));
        admin = userRepository.findByEmail("crop-admin@test.com")
                .orElseGet(() -> userRepository.save(new User("Crop Admin", "crop-admin@test.com", passwordEncoder.encode("TestPass123"), Role.ADMIN)));

        ownerToken = jwtService.generateToken(ownerFarmer.getEmail(), ownerFarmer.getRole().name());
        otherToken = jwtService.generateToken(otherFarmer.getEmail(), otherFarmer.getRole().name());
        adminToken = jwtService.generateToken(admin.getEmail(), admin.getRole().name());
    }

    @Test
    void cropsEndpointReturnsSupportedCatalogAndRejectsUnknownCropOnAnalyze() throws Exception {
        mockMvc.perform(get("/api/crop-image/crops")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count", greaterThan(10)))
                .andExpect(jsonPath("$.crops", hasItem("Tomato")))
                .andExpect(jsonPath("$.crops", hasItem("Potato")));

        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        MockMultipartFile file = new MockMultipartFile("file", "leaf.png", "image/png", pngBytes);

        mockMvc.perform(multipart("/api/crop-image/analyze?crop=InvalidCropXYZ")
                        .file(file)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void cropAwareServicePassesCropStoresMetadataAndIncludesInPdfReport() throws Exception {
        AtomicReference<String> capturedQuery = new AtomicReference<>();

        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/crops", exchange -> {
            byte[] resp = "{\"crops\":[\"Tomato\",\"Potato\",\"Apple\"],\"count\":3}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, resp.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(resp);
            }
        });
        server.createContext("/predict", exchange -> {
            capturedQuery.set(exchange.getRequestURI().getQuery());
            byte[] respBytes = """
                    {
                      "disease": "Tomato___Early_blight",
                      "confidence": 87.5,
                      "recommendation": "Apply preventive copper fungicide.",
                      "low_confidence": false,
                      "crop_filter_applied": true,
                      "selected_crop": "Tomato",
                      "top_predictions": [
                        {"disease": "Tomato___Early_blight", "confidence": 87.5, "recommendation": "Apply preventive copper fungicide."}
                      ]
                    }
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, respBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(respBytes);
            }
        });
        server.start();

        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
            CropCatalogService catalog = new CropCatalogService(RestClient.builder(), baseUrl, 1000);
            List<String> crops = catalog.getSupportedCrops();
            assertEquals(3, crops.size());
            assertEquals("Tomato", catalog.validateAndNormalizeCrop("tomato"));

            CropImageAnalysisService svc = new CropImageAnalysisService(
                    analysisRepository, RestClient.builder(), new ObjectMapper(), baseUrl, 1, 0L
            );
            svc.setScanFeedbackRepository(scanFeedbackRepository);

            Path imageFile = tempDir.resolve("tomato.png");
            Files.write(imageFile, new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
            CropImageAnalysis saved = svc.analyzeImage(ownerFarmer, "tomato.png", imageFile, false, "Tomato");

            assertTrue(capturedQuery.get().contains("crop=Tomato"));
            assertEquals("Tomato", saved.getSelectedCrop());

            byte[] pdf = pdfReportService.generateAnalysisReport(saved, svc.parseTopPredictions(saved), ownerFarmer, List.of());
            assertTrue(new String(pdf, 0, 4, StandardCharsets.US_ASCII).startsWith("%PDF"));
            try (PdfReader reader = new PdfReader(pdf)) {
                String extracted = new PdfTextExtractor(reader).getTextFromPage(1);
                assertTrue(extracted.contains("Selected Crop"));
                assertTrue(extracted.contains("Tomato"));
            }
        } finally {
            server.stop(0);
        }
    }

    @Test
    void feedbackIsOwnerOnlyAndAdminModelEvaluationComputesRealRates() throws Exception {
        CropImageAnalysis scan = new CropImageAnalysis(
                ownerFarmer, "tomato-leaf.png", "Tomato___Early_blight", 82.0, "Remove lower leaves."
        );
        scan.setSelectedCrop("Tomato");
        scan.setLowConfidence(false);
        scan = analysisRepository.save(scan);

        // Owner submits negative feedback with actual disease
        mockMvc.perform(post("/api/crop-image/" + scan.getId() + "/feedback")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isCorrect\":false,\"actualDisease\":\"Tomato___Late_blight\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isCorrect").value(false))
                .andExpect(jsonPath("$.actualDisease").value("Tomato___Late_blight"));

        // Different farmer is blocked with 403
        mockMvc.perform(post("/api/crop-image/" + scan.getId() + "/feedback")
                        .header("Authorization", "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isCorrect\":true}"))
                .andExpect(status().isForbidden());

        // Non-admin cannot read /api/admin/model-evaluation
        mockMvc.perform(get("/api/admin/model-evaluation")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isForbidden());

        // Admin reads computed evaluation metrics with honest empty offline report state
        mockMvc.perform(get("/api/admin/model-evaluation")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFeedback").value(1))
                .andExpect(jsonPath("$.correctCount").value(0))
                .andExpect(jsonPath("$.incorrectCount").value(1))
                .andExpect(jsonPath("$.agreementRate").value(0.0))
                .andExpect(jsonPath("$.offlineEvaluationAvailable").value(false));

        // Update owner feedback to correct -> agreement rate becomes 100.0%
        MvcResult updateRes = mockMvc.perform(post("/api/crop-image/" + scan.getId() + "/feedback")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isCorrect\":true}"))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(updateRes.getResponse().getContentAsString().contains("true"));

        mockMvc.perform(get("/api/admin/model-evaluation")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFeedback").value(1))
                .andExpect(jsonPath("$.correctCount").value(1))
                .andExpect(jsonPath("$.agreementRate").value(100.0));
    }
}
