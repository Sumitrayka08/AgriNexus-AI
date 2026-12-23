package com.agrinexus;

import com.agrinexus.dto.AlertDtos.AlertsListResponse;
import com.agrinexus.entity.*;
import com.agrinexus.repository.*;
import com.agrinexus.service.AlertService;
import com.agrinexus.service.JwtService;
import com.agrinexus.service.OpenMeteoClient;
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
import java.time.ZoneId;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@TestPropertySource(properties = {
        "JWT_SECRET=PhaseMWorkflowTestsJwtSecret32BytesLong!!",
        "spring.datasource.url=jdbc:h2:mem:phasemdb;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "rate-limit.enabled=false",
        "agrinexus.schemes.reverify-days=90"
})
class PhaseMWorkflowTests {

    @Autowired private WebApplicationContext context;
    @Autowired private UserRepository userRepository;
    @Autowired private FarmRepository farmRepository;
    @Autowired private CropRepository cropRepository;
    @Autowired private SchemeRepository schemeRepository;
    @Autowired private EquipmentListingRepository equipmentRepository;
    @Autowired private EquipmentBookingRepository bookingRepository;
    @Autowired private AlertService alertService;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;

    @MockitoBean private OpenMeteoClient openMeteoClient;
    @MockitoBean private WeatherService weatherService;

    private MockMvc mockMvc;
    private User adminUser;
    private User farmerOwner;
    private User farmerRenter;
    private String adminToken;
    private String farmerToken;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        bookingRepository.deleteAll();
        equipmentRepository.deleteAll();
        cropRepository.deleteAll();
        farmRepository.deleteAll();
        schemeRepository.deleteAll();
        userRepository.deleteAll();

        adminUser = userRepository.save(new User("M Admin", "m-admin@test.com", passwordEncoder.encode("secret1234"), Role.ADMIN));
        farmerOwner = userRepository.save(new User("M Owner", "m-owner@test.com", passwordEncoder.encode("secret1234"), Role.FARMER));
        farmerRenter = userRepository.save(new User("M Renter", "m-renter@test.com", passwordEncoder.encode("secret1234"), Role.FARMER));

        adminToken = jwtService.generateToken(adminUser.getEmail(), adminUser.getRole().name());
        farmerToken = jwtService.generateToken(farmerOwner.getEmail(), farmerOwner.getRole().name());

        when(openMeteoClient.fetchForecast(anyDouble(), anyDouble())).thenReturn(null);
    }

    @Test
    void schemeDraftImportVerificationActivationAndStalenessFlow() throws Exception {
        // Seed one stale ACTIVE scheme (> 90 days since verification)
        Scheme stale = new Scheme();
        stale.setCode("STALE-ACTIVE-91");
        stale.setName("Stale Active Scheme");
        stale.setState("ALL");
        stale.setOfficialUrl("https://pmkisan.gov.in");
        stale.setSourceNote("Old verification note");
        stale.setStatus("ACTIVE");
        stale.setIsSample(false);
        stale.setLastVerifiedOn(LocalDate.now(ZoneId.of("Asia/Kolkata")).minusDays(95));
        stale.setBenefitSummary("Legacy benefit");
        schemeRepository.save(stale);

        // Import drafts as ADMIN
        mockMvc.perform(post("/api/admin/schemes/import-drafts")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.importedCount", greaterThanOrEqualTo(5)));

        // DRAFT schemes MUST NOT appear in farmer /api/schemes/matched
        mockMvc.perform(get("/api/schemes/matched")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.schemes[*].code", not(hasItem("CENTRAL-PM-KISAN-DRAFT"))));

        // Admin listing includes needsReverification=true on STALE-ACTIVE-91
        mockMvc.perform(get("/api/admin/schemes")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.code=='STALE-ACTIVE-91')].needsReverification", contains(true)))
                .andExpect(jsonPath("$[?(@.code=='CENTRAL-PM-KISAN-DRAFT')].status", contains("DRAFT")));

        Scheme importedDraft = schemeRepository.findByCode("CENTRAL-PM-KISAN-DRAFT").orElseThrow();

        // Activation MUST fail if confirmation checkbox is false
        mockMvc.perform(post("/api/admin/schemes/" + importedDraft.getId() + "/verify-activate")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "confirmedOfficialSource": false,
                                  "officialUrl": "https://pmkisan.gov.in",
                                  "sourceNote": "Checked on portal"
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Activation succeeds when confirmed=true and valid URL/note provided
        mockMvc.perform(post("/api/admin/schemes/" + importedDraft.getId() + "/verify-activate")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "confirmedOfficialSource": true,
                                  "officialUrl": "https://pmkisan.gov.in",
                                  "sourceNote": "Verified directly against pmkisan.gov.in"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.isSample").value(false));

        // Now farmer sees the activated scheme with isSample=false
        mockMvc.perform(get("/api/schemes/matched")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.schemes[*].code", hasItem("CENTRAL-PM-KISAN-DRAFT")));
    }

    @Test
    void cropPoolAndEquipmentBookingAlertsWorkAcrossOwnerAndRenter() {
        Farm farm = new Farm("M Plot", "Telangana", 3.5, "Loamy", "Drip", farmerOwner);
        farm = farmRepository.save(farm);

        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        Crop harvestSoonCrop = new Crop();
        harvestSoonCrop.setFarm(farm);
        harvestSoonCrop.setCropName("Paddy");
        harvestSoonCrop.setSowingDate(today.minusDays(90));
        harvestSoonCrop.setExpectedHarvestDate(today.plusDays(9));
        harvestSoonCrop.setStatus("FLOWERING");
        cropRepository.save(harvestSoonCrop);

        EquipmentListing equip = new EquipmentListing();
        equip.setOwner(farmerOwner);
        equip.setTitle("Kubota Harvester");
        equip.setEquipmentType("HARVESTER");
        equip.setState("Telangana");
        equip.setDistrict("Karimnagar");
        equip.setVillage("Huzurabad");
        equip.setHourlyRateInr(1200.0);
        equip = equipmentRepository.save(equip);

        EquipmentBooking pendingReq = new EquipmentBooking();
        pendingReq.setEquipment(equip);
        pendingReq.setOwner(farmerOwner);
        pendingReq.setRenter(farmerRenter);
        pendingReq.setStartTime(LocalDateTime.now(ZoneId.of("Asia/Kolkata")).plusDays(2));
        pendingReq.setEndTime(LocalDateTime.now(ZoneId.of("Asia/Kolkata")).plusDays(2).plusHours(4));
        pendingReq.setEstimatedCostInr(4800.0);
        pendingReq.setStatus("REQUESTED");
        bookingRepository.save(pendingReq);

        EquipmentBooking acceptedReq = new EquipmentBooking();
        acceptedReq.setEquipment(equip);
        acceptedReq.setOwner(farmerOwner);
        acceptedReq.setRenter(farmerRenter);
        acceptedReq.setStartTime(LocalDateTime.now(ZoneId.of("Asia/Kolkata")).plusDays(1));
        acceptedReq.setEndTime(LocalDateTime.now(ZoneId.of("Asia/Kolkata")).plusDays(1).plusHours(3));
        acceptedReq.setEstimatedCostInr(3600.0);
        acceptedReq.setStatus("ACCEPTED");
        bookingRepository.save(acceptedReq);

        AlertsListResponse ownerAlerts = alertService.getAlertsForUser(farmerOwner, "en", false);
        assertTrue(ownerAlerts.getAlerts().stream().anyMatch(a -> "POOL".equals(a.getSource())));
        assertTrue(ownerAlerts.getAlerts().stream().anyMatch(a -> "BOOKING_REQUEST".equals(a.getSource())));

        AlertsListResponse renterAlerts = alertService.getAlertsForUser(farmerRenter, "te", false);
        assertTrue(renterAlerts.getAlerts().stream().anyMatch(a -> "BOOKING_ACCEPTED".equals(a.getSource())));
    }
}
