package com.agrinexus;

import com.agrinexus.config.RateLimitingFilter;
import com.agrinexus.entity.Farm;
import com.agrinexus.entity.IrrigationInformation;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.repository.FarmRepository;
import com.agrinexus.repository.IrrigationInformationRepository;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.JwtService;
import com.agrinexus.service.OpenMeteoClient;
import com.agrinexus.service.VoiceIntentService;
import com.agrinexus.service.WeatherService;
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
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@TestPropertySource(properties = {
        "JWT_SECRET=TestSecretKeyForMavenBuildsWithSufficientLength32Bytes!",
        "spring.datasource.url=jdbc:h2:mem:voicealertdb;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "rate-limit.enabled=true",
        "rate-limit.voice.capacity=20",
        "agrinexus.voice.bhashini.enabled=false"
})
class VoiceAndAlertTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FarmRepository farmRepository;

    @Autowired
    private IrrigationInformationRepository irrigationRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private VoiceIntentService voiceIntentService;

    @Autowired
    private RateLimitingFilter rateLimitingFilter;

    @MockitoBean
    private OpenMeteoClient openMeteoClient;

    private MockMvc mockMvc;
    private String farmerToken;
    private String otherFarmerToken;
    private Farm farmerFarm;
    private Farm otherFarm;

    @BeforeEach
    void setUp() {
        rateLimitingFilter.clearBuckets();
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        User farmer = userRepository.findByEmail("g-farmer@test.com").orElseGet(() ->
                userRepository.save(new User("G Farmer", "g-farmer@test.com", passwordEncoder.encode("Pass1234!"), Role.FARMER)));
        User other = userRepository.findByEmail("g-other@test.com").orElseGet(() ->
                userRepository.save(new User("Other Farmer", "g-other@test.com", passwordEncoder.encode("Pass1234!"), Role.FARMER)));

        farmerToken = jwtService.generateToken(farmer.getEmail(), farmer.getRole().name());
        otherFarmerToken = jwtService.generateToken(other.getEmail(), other.getRole().name());

        List<Farm> farmerFarms = farmRepository.findByUser(farmer);
        farmerFarm = farmerFarms.isEmpty()
                ? farmRepository.save(new Farm("G Green Plot", "Nizamabad", 3.5, "Black Soil", "Drip", farmer))
                : farmerFarms.get(0);
        if (farmerFarm.getLatitude() == null) {
            farmerFarm.setLatitude(18.6725);
            farmerFarm.setLongitude(78.0941);
            farmerFarm = farmRepository.save(farmerFarm);
        }

        List<Farm> otherFarms = farmRepository.findByUser(other);
        otherFarm = otherFarms.isEmpty()
                ? farmRepository.save(new Farm("Private Plot", "Guntur", 2.0, "Loamy", "Drip", other))
                : otherFarms.get(0);

        if (irrigationRepository.findByFarmId(farmerFarm.getId()).isEmpty()) {
            irrigationRepository.save(new IrrigationInformation(
                    farmerFarm, "Drip", "Every 3 days", "Borewell",
                    LocalDate.now().minusDays(3), LocalDate.now(), "Morning cycle"
            ));
        }

        LocalDateTime now = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0);
        List<OpenMeteoClient.HourlyForecastPoint> mockHourly = List.of(
                new OpenMeteoClient.HourlyForecastPoint(now.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME), 25.0, 62.0, 0.0, 10, 6.0, 1),
                new OpenMeteoClient.HourlyForecastPoint(now.plusHours(1).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME), 26.0, 60.0, 0.0, 10, 7.0, 1),
                new OpenMeteoClient.HourlyForecastPoint(now.plusDays(1).withHour(10).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME), 24.0, 88.0, 5.0, 85, 11.0, 63)
        );
        when(openMeteoClient.fetchHourlyForecast(anyDouble(), anyDouble())).thenReturn(mockHourly);
    }

    @Test
    void multilingualIntentDetectionHandlesEnglishHindiAndTelugu() {
        assertEquals(VoiceIntentService.Intent.SPRAY_WINDOW, voiceIntentService.detectIntent("If it rains tomorrow when should I spray?"));
        assertEquals(VoiceIntentService.Intent.SPRAY_WINDOW, voiceIntentService.detectIntent("कल छिड़काव कब करना चाहिए"));
        assertEquals(VoiceIntentService.Intent.SPRAY_WINDOW, voiceIntentService.detectIntent("రేపు వర్షం పడితే ఎప్పుడు పిచికారీ చేయాలి"));

        assertEquals(VoiceIntentService.Intent.OPEN_SCANNER, voiceIntentService.detectIntent("पत्ती रोग की जांच खोलो"));
        assertEquals(VoiceIntentService.Intent.OPEN_SCANNER, voiceIntentService.detectIntent("ఆకు వ్యాధి స్కాన్ చేయాలి"));

        assertEquals(VoiceIntentService.Intent.SCHEMES, voiceIntentService.detectIntent("सरकारी योजना दिखाओ"));
        assertEquals(VoiceIntentService.Intent.SCHEMES, voiceIntentService.detectIntent("ప్రభుత్వ పథకాలు చెప్పండి"));
    }

    @Test
    void unauthenticatedRequestsAreRejectedWith401() throws Exception {
        mockMvc.perform(get("/api/advice/spray-window"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/alerts"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/voice/query")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"spray window\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ownerOnlyCheckBlocksOtherFarmerFromReadingAnotherFarmersSprayWindow() throws Exception {
        mockMvc.perform(get("/api/advice/spray-window")
                        .header("Authorization", "Bearer " + otherFarmerToken)
                        .param("farmId", String.valueOf(farmerFarm.getId())))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void sprayWindowVoiceBriefAndPersistentAlertDismissalWorkEndToEnd() throws Exception {
        mockMvc.perform(get("/api/advice/spray-window")
                        .header("Authorization", "Bearer " + farmerToken)
                        .param("farmId", String.valueOf(farmerFarm.getId()))
                        .param("crop", "Tomato")
                        .param("lang", "hi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.farmId").value(farmerFarm.getId()))
                .andExpect(jsonPath("$.currentStatus", is(in(List.of("GREEN", "YELLOW", "RED")))))
                .andExpect(jsonPath("$.rainTomorrowAnswer").isNotEmpty());

        mockMvc.perform(get("/api/voice/capabilities")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provider").value("browser"))
                .andExpect(jsonPath("$.bhashiniEnabled").value(false));

        // Bhashini proxy cleanly returns 503 fallback when disabled
        mockMvc.perform(post("/api/voice/asr")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"audioBase64\":\"UklGRg==\",\"lang\":\"te\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.fallbackToBrowser").value(true));

        mockMvc.perform(post("/api/voice/query")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"రేపు పిచికారీ చేయవచ్చా\",\"lang\":\"te\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.intent").value("SPRAY_WINDOW"))
                .andExpect(jsonPath("$.route").value("/farmer/spray-window"))
                .andExpect(jsonPath("$.spokenReply").isNotEmpty());

        // Alerts & dismissal persistence
        String alertsJson = mockMvc.perform(get("/api/alerts")
                        .header("Authorization", "Bearer " + farmerToken)
                        .param("lang", "en"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alerts", hasSize(greaterThanOrEqualTo(1))))
                .andReturn().getResponse().getContentAsString();

        String firstKey = alertsJson.replaceAll(".*\"alertKey\":\"([^\"]+)\".*", "$1");

        mockMvc.perform(post("/api/alerts/dismiss")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"alertKey\":\"" + firstKey + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dismissed").value(true));

        mockMvc.perform(get("/api/alerts")
                        .header("Authorization", "Bearer " + farmerToken)
                        .param("lang", "en"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alerts[*].alertKey", not(hasItem(firstKey))))
                .andExpect(jsonPath("$.dismissedCount", greaterThanOrEqualTo(1)));

        mockMvc.perform(get("/api/brief/today")
                        .header("Authorization", "Bearer " + farmerToken)
                        .param("lang", "en"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.spokenText").isNotEmpty())
                .andExpect(jsonPath("$.weatherLine").isNotEmpty());

        // Low literacy preference persistence
        mockMvc.perform(patch("/api/farmer/preferences")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"lowLiteracyMode\":true,\"preferredLanguage\":\"te\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lowLiteracyMode").value(true))
                .andExpect(jsonPath("$.preferredLanguage").value("te"));
    }
}
