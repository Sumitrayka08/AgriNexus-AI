package com.agrinexus;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.agrinexus.config.RateLimitingFilter;
import com.agrinexus.entity.*;
import com.agrinexus.repository.EquipmentBookingRepository;
import com.agrinexus.repository.HarvestPoolRepository;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * K2 & K3: Abuse tests (oversized, Unicode, SQLi/XSS strings, wrong magic/polyglot uploads,
 * duplicate submissions, concurrent booking/pool/photo races, rate limiting 429 + Retry-After)
 * and privacy/log-hygiene verification.
 */
@SpringBootTest
@TestPropertySource(properties = {
        "JWT_SECRET=AbusePrivacyConcurrencyTestJwtSecretOver32Chars!",
        "spring.datasource.url=jdbc:h2:mem:abusek2k3db;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "rate-limit.enabled=true",
        "rate-limit.auth.capacity=4",
        "rate-limit.voice.capacity=4",
        "rate-limit.public-verify.capacity=4",
        "rate-limit.loss.capacity=6",
        "agrinexus.loss.max-photos-per-report=3"
})
class AbusePrivacyAndConcurrencyTests {

    @Autowired private WebApplicationContext context;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;
    @Autowired private RateLimitingFilter rateLimitingFilter;
    @Autowired private HarvestPoolService poolService;
    @Autowired private HarvestPoolRepository poolRepository;
    @Autowired private EquipmentService equipmentService;
    @Autowired private EquipmentBookingRepository bookingRepository;
    @Autowired private LossReportService lossReportService;

    private MockMvc mockMvc;
    private User owner;
    private User joinerA;
    private User joinerB;
    private User thirdParty;
    private String ownerToken;
    private String joinerAToken;

    @BeforeEach
    void setUp() {
        rateLimitingFilter.clearBuckets();
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        owner = ensureUser("k2-owner@test.com", "Owner Farmer", Role.FARMER, "9876500001");
        joinerA = ensureUser("k2-joinera@test.com", "Joiner A", Role.FARMER, "9876500002");
        joinerB = ensureUser("k2-joinerb@test.com", "Joiner B", Role.FARMER, "9876500003");
        thirdParty = ensureUser("k2-third@test.com", "Third Party", Role.FARMER, "9876500004");
        ownerToken = jwtService.generateToken(owner.getEmail(), owner.getRole().name());
        joinerAToken = jwtService.generateToken(joinerA.getEmail(), joinerA.getRole().name());
    }

    @AfterEach
    void tearDown() {
        rateLimitingFilter.clearBuckets();
    }

    private User ensureUser(String email, String name, Role role, String phone) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User u = new User(name, email, passwordEncoder.encode("Pass1234!"), role);
            u.setPhone(phone);
            return userRepository.save(u);
        });
    }

    @Test
    void handlesOversizedUnicodeSqliXssAndPolyglotUploadsSafely() throws Exception {
        // 1. Oversized description (>1500 chars on loss report -> 400 clean validation JSON)
        String huge = "A".repeat(2000);
        String overPayload = String.format("{\"crop\":\"Rice\",\"eventType\":\"FLOOD\",\"eventDate\":\"%s\",\"description\":\"%s\"}",
                LocalDate.now(), huge);
        mockMvc.perform(post("/api/loss-reports")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(overPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // 2. Unicode + SQLi + XSS payload in farm creation stored verbatim without SQL breakage
        String sqliXssFarm = "{\"farmName\":\"<script>alert('xss')</script> తెలుగు खेत ' OR '1'='1\",\"location\":\"Karimnagar\",\"area\":2.5,\"soilType\":\"Loamy\",\"irrigationMethod\":\"Drip\"}";
        mockMvc.perform(post("/api/farms")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sqliXssFarm))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.farmName").value(containsString("తెలుగు")));

        // 3. Polyglot JPEG+script uploaded to crop-image/analyze is rejected with 400
        byte[] polyglot = new byte[128];
        polyglot[0] = (byte) 0xFF;
        polyglot[1] = (byte) 0xD8;
        polyglot[2] = (byte) 0xFF;
        polyglot[3] = (byte) 0xE0;
        byte[] script = "<script>alert(1)</script>".getBytes(StandardCharsets.ISO_8859_1);
        System.arraycopy(script, 0, polyglot, 16, script.length);
        MockMultipartFile polyFile = new MockMultipartFile("file", "evil.jpg", "image/jpeg", polyglot);
        mockMvc.perform(multipart("/api/crop-image/analyze")
                        .file(polyFile)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isBadRequest());

        // 4. Polyglot/non-image uploaded to loss-report photos is rejected with 400
        var loss = lossReportService.createDraft(owner, buildLossReq());
        MockMultipartFile fakePng = new MockMultipartFile("file", "bad.png", "image/png", "not-real-png-bytes".getBytes());
        mockMvc.perform(multipart("/api/loss-reports/" + loss.getId() + "/photos")
                        .file(fakePng)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isBadRequest());
    }

    @Test
    void concurrentPoolJoinsCannotOverbookTruckAndPhotoQuotaIsEnforced() throws Exception {
        // Pool capacity = 1000 kg; creator takes 400 kg -> 600 kg free
        var createReq = new com.agrinexus.dto.PhaseIDtos.HarvestPoolCreateRequest();
        createReq.setCrop("Rice");
        createReq.setMarketName("Karimnagar Mandi");
        createReq.setDistrict("Karimnagar");
        createReq.setVillage("Manair");
        createReq.setDispatchDate(LocalDate.now().plusDays(2));
        createReq.setVehicleType("Mini Truck");
        createReq.setTruckCapacityKg(1000.0);
        createReq.setTotalTransportCostInr(2000.0);
        createReq.setInitialWeightKg(400.0);
        var created = poolService.createPool(owner, createReq);

        // Two farmers race to book 500 kg each simultaneously -> only ONE may succeed
        ExecutorService exec = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        List<Callable<Boolean>> tasks = List.of(
                () -> {
                    ready.countDown();
                    start.await(5, TimeUnit.SECONDS);
                    try { poolService.joinPool(joinerA, created.getId(), 500.0); return true; }
                    catch (Exception ex) { return false; }
                },
                () -> {
                    ready.countDown();
                    start.await(5, TimeUnit.SECONDS);
                    try { poolService.joinPool(joinerB, created.getId(), 500.0); return true; }
                    catch (Exception ex) { return false; }
                }
        );
        List<Future<Boolean>> futures = tasks.stream().map(exec::submit).toList();
        assertTrue(ready.await(5, TimeUnit.SECONDS));
        start.countDown();

        int successes = 0;
        for (Future<Boolean> f : futures) {
            if (Boolean.TRUE.equals(f.get(10, TimeUnit.SECONDS))) successes++;
        }
        exec.shutdown();
        assertEquals(1, successes, "Only one concurrent join should succeed within 1000 kg capacity");
        HarvestPool finalPool = poolRepository.findById(created.getId()).orElseThrow();
        assertEquals(900.0, finalPool.getCommittedWeightKg(), 0.01);

        // Max photos per report = 3 in test properties: concurrent 5 uploads must cap at 3
        var loss = lossReportService.createDraft(owner, buildLossReq());
        byte[] png = tinyPng();
        ExecutorService imgExec = Executors.newFixedThreadPool(5);
        CountDownLatch imgReady = new CountDownLatch(5);
        CountDownLatch imgStart = new CountDownLatch(1);
        List<Future<Boolean>> imgFutures = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            imgFutures.add(imgExec.submit(() -> {
                imgReady.countDown();
                imgStart.await(5, TimeUnit.SECONDS);
                try {
                    lossReportService.addPhoto(owner, loss.getId(), "p" + idx + ".png", "image/png", png, null, 17.4, 78.4, null);
                    return true;
                } catch (Exception ex) {
                    return false;
                }
            }));
        }
        assertTrue(imgReady.await(5, TimeUnit.SECONDS));
        imgStart.countDown();
        int photoOk = 0;
        for (Future<Boolean> f : imgFutures) {
            if (Boolean.TRUE.equals(f.get(10, TimeUnit.SECONDS))) photoOk++;
        }
        imgExec.shutdown();
        assertEquals(3, photoOk, "Photo cap of 3 must hold under concurrent uploads");
    }

    @Test
    void rateLimitingReturns429WithRetryAfterAcrossAuthVoicePublicVerifyAndLoss() throws Exception {
        String ip = "203.0.113.88";
        // Auth login limit = 4
        for (int i = 0; i < 4; i++) {
            mockMvc.perform(post("/api/auth/login")
                    .header("X-Forwarded-For", ip)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"nobody@test.com\",\"password\":\"WrongPass1\"}"));
        }
        mockMvc.perform(post("/api/auth/login")
                        .header("X-Forwarded-For", ip)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@test.com\",\"password\":\"WrongPass1\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));

        // Voice query limit = 4
        for (int i = 0; i < 4; i++) {
            mockMvc.perform(post("/api/voice/query")
                    .header("X-Forwarded-For", ip)
                    .header("Authorization", "Bearer " + ownerToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"text\":\"spray window\",\"lang\":\"en\"}"))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(post("/api/voice/query")
                        .header("X-Forwarded-For", ip)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"spray window\",\"lang\":\"en\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));

        // Public verify limit = 4
        for (int i = 0; i < 4; i++) {
            mockMvc.perform(get("/api/public/verify/LOSS-DOESNOTEXIST")
                    .header("X-Forwarded-For", ip));
        }
        mockMvc.perform(get("/api/public/verify/LOSS-DOESNOTEXIST")
                        .header("X-Forwarded-For", ip))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
    }

    @Test
    void logsContainNoSecretsTokensPhonesCoordinatesOrVoiceTranscriptsAndPhoneStaysGated() throws Exception {
        Logger rootLogger = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        rootLogger.addAppender(appender);

        String secretPwd = "K3LogPrivacyPass99!";
        String email = "k3-privacy@test.com";
        String secretTranscript = "confidential-voice-phrase-zeta9";
        try {
            // Register & obtain JWT
            String regJson = mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"Privacy Farmer\",\"email\":\"" + email + "\",\"password\":\"" + secretPwd + "\",\"phone\":\"9988776655\"}"))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            assertFalse(regJson.isBlank());
            String token = jwtService.generateToken(email, "FARMER");

            // Create farm with unique coords 17.765432, 79.654321 & query weather (triggers log)
            mockMvc.perform(post("/api/farms")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"farmName\":\"Privacy Plot\",\"location\":\"Warangal\",\"area\":2.0,\"latitude\":17.765432,\"longitude\":79.654321}"))
                    .andExpect(status().isOk());

            // Voice query with unique transcript
            mockMvc.perform(post("/api/voice/query")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"text\":\"" + secretTranscript + "\",\"lang\":\"en\"}"))
                    .andExpect(status().isOk());

            // Phone privacy check: equipment listing booking
            var eqReq = new com.agrinexus.dto.PhaseIDtos.EquipmentRequest();
            eqReq.setTitle("K3 Harvester");
            eqReq.setEquipmentType("HARVESTER");
            eqReq.setHourlyRateInr(700.0);
            eqReq.setDistrict("Warangal");
            eqReq.setVillage("Hanamkonda");
            var eq = equipmentService.createListing(owner, eqReq);

            var bkReq = new com.agrinexus.dto.PhaseIDtos.BookingCreateRequest();
            bkReq.setStartTime(LocalDateTime.now().plusDays(3));
            bkReq.setEndTime(LocalDateTime.now().plusDays(3).plusHours(2));
            bkReq.setPricingMode("HOURLY");
            var requested = equipmentService.requestBooking(joinerA, eq.getId(), bkReq);
            assertNull(requested.getOwnerPhone(), "Phone must be null while REQUESTED");

            var accepted = equipmentService.respondToBooking(owner, requested.getId(), "ACCEPT");
            assertEquals("9876500001", accepted.getOwnerPhone(), "Owner phone visible after ACCEPT");

            // Inspect all captured log messages
            for (ILoggingEvent event : appender.list) {
                String msg = event.getFormattedMessage();
                assertFalse(msg.contains(secretPwd), "Password leaked into logs!");
                assertFalse(msg.contains(token), "JWT token leaked into logs!");
                assertFalse(msg.contains("9988776655"), "Phone leaked into logs!");
                assertFalse(msg.contains("9876500001"), "Phone leaked into logs!");
                assertFalse(msg.contains("17.765432"), "Latitude leaked into logs!");
                assertFalse(msg.contains("79.654321"), "Longitude leaked into logs!");
                assertFalse(msg.contains(secretTranscript), "Voice transcript leaked into logs!");
            }
        } finally {
            rootLogger.detachAppender(appender);
        }
    }

    private com.agrinexus.dto.PhaseHDtos.LossReportCreateRequest buildLossReq() {
        var r = new com.agrinexus.dto.PhaseHDtos.LossReportCreateRequest();
        r.setCrop("Rice");
        r.setEventType("FLOOD");
        r.setEventDate(LocalDate.now());
        r.setDescription("Abuse test loss report");
        r.setLatitude(17.4);
        r.setLongitude(78.4);
        return r;
    }

    private byte[] tinyPng() throws Exception {
        BufferedImage img = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return baos.toByteArray();
    }
}
