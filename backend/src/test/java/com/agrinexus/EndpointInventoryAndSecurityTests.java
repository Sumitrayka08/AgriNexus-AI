package com.agrinexus;

import com.agrinexus.entity.*;
import com.agrinexus.repository.*;
import com.agrinexus.service.EquipmentService;
import com.agrinexus.service.JwtService;
import com.agrinexus.service.LossReportService;
import com.agrinexus.service.RagAssistantService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * K1: Enumerates every controller endpoint via RequestMappingHandlerMapping,
 * fails if any new endpoint lacks an entry in DOCUMENTED_ENDPOINTS, asserts 401
 * unauthenticated on every non-public endpoint, 403 for wrong roles, and 403/404
 * IDOR isolation across every farmer-owned {id} resource.
 */
@SpringBootTest
@TestPropertySource(properties = {
        "JWT_SECRET=EndpointInventoryTestJwtSecretOver32BytesLong!",
        "spring.datasource.url=jdbc:h2:mem:inventoryk1db;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "rate-limit.enabled=false"
})
class EndpointInventoryAndSecurityTests {

    private enum AccessPolicy {
        PUBLIC,
        AUTHENTICATED,
        EXPERT_OR_ADMIN,
        ADMIN_ONLY
    }

    private static final Map<String, AccessPolicy> DOCUMENTED_ENDPOINTS = buildDocumentedEndpoints();

    private static Map<String, AccessPolicy> buildDocumentedEndpoints() {
        Map<String, AccessPolicy> m = new TreeMap<>();
        // Public
        m.put("GET /api/health", AccessPolicy.PUBLIC);
        m.put("POST /api/auth/register", AccessPolicy.PUBLIC);
        m.put("POST /api/auth/login", AccessPolicy.PUBLIC);
        m.put("GET /api/public/verify/{reportId}", AccessPolicy.PUBLIC);
        m.put("GET /api/public/status", AccessPolicy.PUBLIC);

        // Auth & Profile
        m.put("GET /api/auth/me", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/farmer/profile", AccessPolicy.AUTHENTICATED);
        m.put("PUT /api/farmer/profile", AccessPolicy.AUTHENTICATED);
        m.put("PATCH /api/farmer/preferences", AccessPolicy.AUTHENTICATED);

        // Farms, Crops, Soil, Irrigation, Weather
        m.put("POST /api/farms", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/farms", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/farms/{id}", AccessPolicy.AUTHENTICATED);
        m.put("PUT /api/farms/{id}", AccessPolicy.AUTHENTICATED);
        m.put("DELETE /api/farms/{id}", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/crops", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/crops", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/crops/farm/{farmId}", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/crops/{id}", AccessPolicy.AUTHENTICATED);
        m.put("PUT /api/crops/{id}", AccessPolicy.AUTHENTICATED);
        m.put("DELETE /api/crops/{id}", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/soil", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/soil/farm/{farmId}", AccessPolicy.AUTHENTICATED);
        m.put("PUT /api/soil/{id}", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/irrigation", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/irrigation/farm/{farmId}", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/irrigation/advice", AccessPolicy.AUTHENTICATED);
        m.put("PUT /api/irrigation/{id}", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/weather", AccessPolicy.AUTHENTICATED);

        // Recommendations, AI Image, Assistant, Advice, Alerts, Voice
        m.put("POST /api/recommendations", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/recommendations", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/ai/warmup", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/crop-image/crops", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/crop-image/analyze", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/crop-image/{id}/feedback", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/crop-image/history", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/crop-image/history/summary", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/crop-image/{id}/report", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/assistant/chat", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/assistant/conversations", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/assistant/conversations/{id}/messages", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/advice/spray-window", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/alerts", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/alerts/dismiss", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/brief/today", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/voice/capabilities", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/voice/query", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/voice/asr", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/voice/translate", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/voice/tts", AccessPolicy.AUTHENTICATED);

        // Schemes & Crop Loss Reports
        m.put("GET /api/schemes/matched", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/schemes", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/msp", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/loss-reports", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/loss-reports/{id}/photos", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/loss-reports/{id}/finalize", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/loss-reports", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/loss-reports/{id}", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/loss-reports/{id}/photos/{photoId}", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/loss-reports/{id}/pdf", AccessPolicy.AUTHENTICATED);

        // Equipment & Harvest Pools
        m.put("GET /api/equipment", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/equipment/mine", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/equipment", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/equipment/{id}/book", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/equipment/bookings", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/equipment/bookings/{bookingId}/respond", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/equipment/bookings/{bookingId}/rate", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/equipment/{id}/report", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/pools", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/pools", AccessPolicy.AUTHENTICATED);
        m.put("POST /api/pools/{id}/join", AccessPolicy.AUTHENTICATED);

        // Expert Queries
        m.put("POST /api/expert/queries", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/expert/queries/my", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/expert/queries/{id}", AccessPolicy.AUTHENTICATED);
        m.put("GET /api/expert/queries/available", AccessPolicy.EXPERT_OR_ADMIN);
        m.put("GET /api/expert/queries", AccessPolicy.EXPERT_OR_ADMIN);
        m.put("PUT /api/expert/queries/{id}/respond", AccessPolicy.EXPERT_OR_ADMIN);
        m.put("PUT /api/expert/queries/{id}/status", AccessPolicy.EXPERT_OR_ADMIN);

        // Admin
        m.put("GET /api/admin/users", AccessPolicy.ADMIN_ONLY);
        m.put("PUT /api/admin/users/{id}/role", AccessPolicy.ADMIN_ONLY);
        m.put("GET /api/admin/analytics", AccessPolicy.ADMIN_ONLY);
        m.put("GET /api/admin/model-evaluation", AccessPolicy.ADMIN_ONLY);
        m.put("POST /api/admin/knowledge", AccessPolicy.ADMIN_ONLY);
        m.put("GET /api/admin/knowledge", AccessPolicy.ADMIN_ONLY);
        m.put("GET /api/admin/knowledge/{id}", AccessPolicy.ADMIN_ONLY);
        m.put("DELETE /api/admin/knowledge/{id}", AccessPolicy.ADMIN_ONLY);
        m.put("GET /api/admin/moderation/reports", AccessPolicy.ADMIN_ONLY);
        m.put("POST /api/admin/moderation/equipment/{id}", AccessPolicy.ADMIN_ONLY);
        m.put("POST /api/admin/moderation/ban/{userId}", AccessPolicy.ADMIN_ONLY);
        m.put("POST /api/admin/moderation/unban/{userId}", AccessPolicy.ADMIN_ONLY);
        m.put("GET /api/admin/schemes", AccessPolicy.ADMIN_ONLY);
        m.put("POST /api/admin/schemes", AccessPolicy.ADMIN_ONLY);
        m.put("PUT /api/admin/schemes/{id}", AccessPolicy.ADMIN_ONLY);
        m.put("DELETE /api/admin/schemes/{id}", AccessPolicy.ADMIN_ONLY);
        m.put("POST /api/admin/schemes/import-csv", AccessPolicy.ADMIN_ONLY);
        m.put("POST /api/admin/schemes/import-drafts", AccessPolicy.ADMIN_ONLY);
        m.put("POST /api/admin/schemes/{id}/verify-activate", AccessPolicy.ADMIN_ONLY);
        m.put("GET /api/admin/msp", AccessPolicy.ADMIN_ONLY);
        m.put("POST /api/admin/msp", AccessPolicy.ADMIN_ONLY);
        m.put("DELETE /api/admin/msp/{id}", AccessPolicy.ADMIN_ONLY);
        return Collections.unmodifiableMap(m);
    }

    @Autowired private WebApplicationContext context;
    @Autowired @Qualifier("requestMappingHandlerMapping") private RequestMappingHandlerMapping handlerMapping;
    @Autowired private UserRepository userRepository;
    @Autowired private FarmRepository farmRepository;
    @Autowired private CropRepository cropRepository;
    @Autowired private SoilInformationRepository soilRepository;
    @Autowired private IrrigationInformationRepository irrigationRepository;
    @Autowired private CropImageAnalysisRepository analysisRepository;
    @Autowired private ExpertQueryRepository queryRepository;
    @Autowired private AssistantConversationRepository conversationRepository;
    @Autowired private LossReportService lossReportService;
    @Autowired private EquipmentService equipmentService;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;

    private MockMvc mockMvc;
    private User farmer1;
    private User farmer2;
    private User farmer3;
    private User expert;
    private User admin;
    private String farmer1Token;
    private String farmer2Token;
    private String farmer3Token;
    private String expertToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        farmer1 = ensureUser("k1-farmer1@test.com", "K1 Farmer One", Role.FARMER);
        farmer2 = ensureUser("k1-farmer2@test.com", "K1 Farmer Two", Role.FARMER);
        farmer3 = ensureUser("k1-farmer3@test.com", "K1 Farmer Three", Role.FARMER);
        expert = ensureUser("k1-expert@test.com", "K1 Expert", Role.EXPERT);
        admin = ensureUser("k1-admin@test.com", "K1 Admin", Role.ADMIN);

        farmer1Token = jwtService.generateToken(farmer1.getEmail(), farmer1.getRole().name());
        farmer2Token = jwtService.generateToken(farmer2.getEmail(), farmer2.getRole().name());
        farmer3Token = jwtService.generateToken(farmer3.getEmail(), farmer3.getRole().name());
        expertToken = jwtService.generateToken(expert.getEmail(), expert.getRole().name());
        adminToken = jwtService.generateToken(admin.getEmail(), admin.getRole().name());
    }

    private User ensureUser(String email, String name, Role role) {
        return userRepository.findByEmail(email)
                .orElseGet(() -> userRepository.save(new User(name, email, passwordEncoder.encode("K1SafePass1!"), role)));
    }

    @Test
    void everyControllerMappingIsDocumentedAndEnforces401And403Policies() throws Exception {
        Set<String> actualEndpoints = new TreeSet<>();
        for (Map.Entry<RequestMappingInfo, HandlerMethod> entry : handlerMapping.getHandlerMethods().entrySet()) {
            HandlerMethod hm = entry.getValue();
            if (!hm.getBeanType().getPackageName().startsWith("com.agrinexus.controller")) {
                continue;
            }
            Set<String> patterns = entry.getKey().getPatternValues();
            Set<RequestMethod> methods = entry.getKey().getMethodsCondition().getMethods();
            if (methods.isEmpty()) {
                fail("Controller mapping without explicit HTTP method: " + patterns + " on " + hm.getShortLogMessage());
            }
            for (RequestMethod method : methods) {
                for (String pattern : patterns) {
                    actualEndpoints.add(method.name() + " " + pattern);
                }
            }
        }

        Set<String> undocumented = new TreeSet<>(actualEndpoints);
        undocumented.removeAll(DOCUMENTED_ENDPOINTS.keySet());
        Set<String> missing = new TreeSet<>(DOCUMENTED_ENDPOINTS.keySet());
        missing.removeAll(actualEndpoints);

        assertTrue(undocumented.isEmpty(), "New controller endpoints must be added to DOCUMENTED_ENDPOINTS: " + undocumented);
        assertTrue(missing.isEmpty(), "Stale entries in DOCUMENTED_ENDPOINTS no longer exist: " + missing);

        for (Map.Entry<String, AccessPolicy> entry : DOCUMENTED_ENDPOINTS.entrySet()) {
            String[] parts = entry.getKey().split(" ", 2);
            HttpMethod method = HttpMethod.valueOf(parts[0]);
            String resolvedPath = parts[1].replaceAll("\\{[^}]+\\}", "999999");
            AccessPolicy policy = entry.getValue();

            if (policy == AccessPolicy.PUBLIC) {
                continue;
            }

            // 1. Unauthenticated must get 401
            MvcResult unauth = mockMvc.perform(buildRequest(method, resolvedPath)).andReturn();
            assertEquals(401, unauth.getResponse().getStatus(),
                    "Expected 401 unauthenticated for " + entry.getKey());

            // 2. Role restriction checks
            if (policy == AccessPolicy.EXPERT_OR_ADMIN) {
                int farmerStatus = mockMvc.perform(buildRequest(method, resolvedPath)
                        .header("Authorization", "Bearer " + farmer1Token)).andReturn().getResponse().getStatus();
                assertEquals(403, farmerStatus, "Expected 403 for FARMER on " + entry.getKey());
            } else if (policy == AccessPolicy.ADMIN_ONLY) {
                int farmerStatus = mockMvc.perform(buildRequest(method, resolvedPath)
                        .header("Authorization", "Bearer " + farmer1Token)).andReturn().getResponse().getStatus();
                int expertStatus = mockMvc.perform(buildRequest(method, resolvedPath)
                        .header("Authorization", "Bearer " + expertToken)).andReturn().getResponse().getStatus();
                assertEquals(403, farmerStatus, "Expected 403 for FARMER on " + entry.getKey());
                assertEquals(403, expertStatus, "Expected 403 for EXPERT on " + entry.getKey());
            }
        }
    }

    @Test
    void secondFarmerGets403Or404OnEveryOwnedResourceAndUsersNeverExposePasswordHash() throws Exception {
        // Seed Farmer1 resources
        Farm farm = farmRepository.save(new Farm("K1 Farm", "Karimnagar", 3.0, "Loamy", "Drip", farmer1));
        Crop crop = cropRepository.save(new Crop("Paddy", "RNR", "Kharif", LocalDate.now(), LocalDate.now().plusDays(110), "GROWING", null, farm));
        SoilInformation soil = new SoilInformation();
        soil.setFarm(farm);
        soil.setSoilType("Loamy");
        soil.setPh(6.8);
        soil = soilRepository.save(soil);

        IrrigationInformation irr = new IrrigationInformation();
        irr.setFarm(farm);
        irr.setIrrigationType("Drip");
        irr.setFrequency("Every 3 days");
        irr = irrigationRepository.save(irr);

        CropImageAnalysis scan = analysisRepository.save(
                new CropImageAnalysis(farmer1, "k1-leaf.png", "Tomato___healthy", 94.0, "Keep monitoring"));
        ExpertQuery query = queryRepository.save(new ExpertQuery(farmer1, "K1 private query question"));
        AssistantConversation convo = conversationRepository.save(new AssistantConversation(farmer1, "Private chat"));

        byte[] pngBytes = createTinyPngBytes();
        var reportReq = new com.agrinexus.dto.PhaseHDtos.LossReportCreateRequest();
        reportReq.setFarmId(farm.getId());
        reportReq.setCrop("Paddy");
        reportReq.setEventType("FLOOD");
        reportReq.setEventDate(LocalDate.now());
        reportReq.setDescription("K1 loss test");
        var lossReport = lossReportService.createDraft(farmer1, reportReq);
        var updatedLoss = lossReportService.addPhoto(farmer1, lossReport.getId(), "leaf.png", "image/png", pngBytes, null, 17.4, 78.4, null);
        Long photoId = updatedLoss.getPhotos().get(0).getId();

        var eqReq = new com.agrinexus.dto.PhaseIDtos.EquipmentRequest();
        eqReq.setTitle("K1 Sprayer");
        eqReq.setEquipmentType("SPRAYER");
        eqReq.setHourlyRateInr(250.0);
        eqReq.setDistrict("Karimnagar");
        eqReq.setVillage("Manair");
        var listing = equipmentService.createListing(farmer1, eqReq);

        var bookReq = new com.agrinexus.dto.PhaseIDtos.BookingCreateRequest();
        bookReq.setStartTime(LocalDateTime.now().plusDays(2));
        bookReq.setEndTime(LocalDateTime.now().plusDays(2).plusHours(2));
        bookReq.setPricingMode("HOURLY");
        var booking = equipmentService.requestBooking(farmer2, listing.getId(), bookReq);

        // Second farmer IDOR checks -> must be 403 or 404
        assertForbiddenOrNotFound(get("/api/farms/" + farm.getId()).header("Authorization", "Bearer " + farmer2Token), "GET farm");
        assertForbiddenOrNotFound(put("/api/farms/" + farm.getId()).header("Authorization", "Bearer " + farmer2Token).contentType(MediaType.APPLICATION_JSON).content("{\"farmName\":\"Hacked\"}"), "PUT farm");
        assertForbiddenOrNotFound(delete("/api/farms/" + farm.getId()).header("Authorization", "Bearer " + farmer2Token), "DELETE farm");
        assertForbiddenOrNotFound(get("/api/weather?farmId=" + farm.getId()).header("Authorization", "Bearer " + farmer2Token), "GET weather");

        assertForbiddenOrNotFound(get("/api/crops/" + crop.getId()).header("Authorization", "Bearer " + farmer2Token), "GET crop");
        assertForbiddenOrNotFound(get("/api/crops/farm/" + farm.getId()).header("Authorization", "Bearer " + farmer2Token), "GET crops by farm");
        assertForbiddenOrNotFound(put("/api/crops/" + crop.getId()).header("Authorization", "Bearer " + farmer2Token).contentType(MediaType.APPLICATION_JSON).content("{\"cropName\":\"Hacked\"}"), "PUT crop");
        assertForbiddenOrNotFound(delete("/api/crops/" + crop.getId()).header("Authorization", "Bearer " + farmer2Token), "DELETE crop");

        assertForbiddenOrNotFound(get("/api/soil/farm/" + farm.getId()).header("Authorization", "Bearer " + farmer2Token), "GET soil by farm");
        assertForbiddenOrNotFound(put("/api/soil/" + soil.getId()).header("Authorization", "Bearer " + farmer2Token).contentType(MediaType.APPLICATION_JSON).content("{\"soilType\":\"Clay\"}"), "PUT soil");

        assertForbiddenOrNotFound(get("/api/irrigation/farm/" + farm.getId()).header("Authorization", "Bearer " + farmer2Token), "GET irrigation by farm");
        assertForbiddenOrNotFound(get("/api/irrigation/advice?farmId=" + farm.getId()).header("Authorization", "Bearer " + farmer2Token), "GET irrigation advice");
        assertForbiddenOrNotFound(put("/api/irrigation/" + irr.getId()).header("Authorization", "Bearer " + farmer2Token).contentType(MediaType.APPLICATION_JSON).content("{\"irrigationType\":\"Flood\"}"), "PUT irrigation");

        assertForbiddenOrNotFound(post("/api/crop-image/" + scan.getId() + "/feedback").header("Authorization", "Bearer " + farmer2Token).contentType(MediaType.APPLICATION_JSON).content("{\"isCorrect\":true}"), "POST scan feedback");
        assertForbiddenOrNotFound(get("/api/crop-image/" + scan.getId() + "/report").header("Authorization", "Bearer " + farmer2Token), "GET scan pdf");

        assertForbiddenOrNotFound(get("/api/loss-reports/" + lossReport.getId()).header("Authorization", "Bearer " + farmer2Token), "GET loss report");
        assertForbiddenOrNotFound(multipart("/api/loss-reports/" + lossReport.getId() + "/photos").file(new MockMultipartFile("file", "p.png", "image/png", pngBytes)).header("Authorization", "Bearer " + farmer2Token), "POST loss photo");
        assertForbiddenOrNotFound(get("/api/loss-reports/" + lossReport.getId() + "/photos/" + photoId).header("Authorization", "Bearer " + farmer2Token), "GET loss photo");
        assertForbiddenOrNotFound(post("/api/loss-reports/" + lossReport.getId() + "/finalize").header("Authorization", "Bearer " + farmer2Token), "POST loss finalize");
        assertForbiddenOrNotFound(get("/api/loss-reports/" + lossReport.getId() + "/pdf").header("Authorization", "Bearer " + farmer2Token), "GET loss pdf");

        assertForbiddenOrNotFound(get("/api/expert/queries/" + query.getId()).header("Authorization", "Bearer " + farmer2Token), "GET expert query");

        assertForbiddenOrNotFound(get("/api/assistant/conversations/" + convo.getId() + "/messages").header("Authorization", "Bearer " + farmer2Token), "GET assistant messages");
        assertForbiddenOrNotFound(post("/api/assistant/chat").header("Authorization", "Bearer " + farmer2Token).contentType(MediaType.APPLICATION_JSON).content("{\"conversationId\":" + convo.getId() + ",\"question\":\"hi\"}"), "POST assistant chat IDOR");

        assertForbiddenOrNotFound(post("/api/equipment/bookings/" + booking.getId() + "/respond").header("Authorization", "Bearer " + farmer3Token).contentType(MediaType.APPLICATION_JSON).content("{\"action\":\"ACCEPT\"}"), "POST booking respond 3rd user");
        assertForbiddenOrNotFound(post("/api/equipment/bookings/" + booking.getId() + "/rate").header("Authorization", "Bearer " + farmer1Token).contentType(MediaType.APPLICATION_JSON).content("{\"rating\":5}"), "POST booking rate by owner");

        // Admin user list never leaks BCrypt password hash
        mockMvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("\"password\""))));
    }

    private void assertForbiddenOrNotFound(RequestBuilder req, String label) throws Exception {
        int status = mockMvc.perform(req).andReturn().getResponse().getStatus();
        assertTrue(status == 403 || status == 404, label + " expected 403 or 404, got " + status);
    }

    private MockHttpServletRequestBuilder buildRequest(HttpMethod method, String path) {
        if (method == HttpMethod.GET) return get(path);
        if (method == HttpMethod.POST) return post(path);
        if (method == HttpMethod.PUT) return put(path);
        if (method == HttpMethod.PATCH) return patch(path);
        if (method == HttpMethod.DELETE) return delete(path);
        throw new IllegalArgumentException("Unsupported method: " + method);
    }

    private byte[] createTinyPngBytes() throws Exception {
        BufferedImage img = new BufferedImage(12, 12, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return baos.toByteArray();
    }
}
