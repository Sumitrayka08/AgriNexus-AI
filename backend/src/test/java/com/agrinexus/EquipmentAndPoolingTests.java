package com.agrinexus;

import com.agrinexus.config.RateLimitingFilter;
import com.agrinexus.dto.PhaseIDtos.*;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.repository.UserRepository;
import com.agrinexus.service.EquipmentService;
import com.agrinexus.service.HarvestPoolService;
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
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@TestPropertySource(properties = {
        "JWT_SECRET=TestSecretKeyForMavenBuildsWithSufficientLength32Bytes!",
        "spring.datasource.url=jdbc:h2:mem:phaseidb;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false",
        "rate-limit.enabled=true"
})
class EquipmentAndPoolingTests {

    @Autowired private WebApplicationContext context;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;
    @Autowired private EquipmentService equipmentService;
    @Autowired private HarvestPoolService harvestPoolService;
    @Autowired private RateLimitingFilter rateLimitingFilter;

    private MockMvc mockMvc;
    private User owner;
    private User renterA;
    private User renterB;
    private User admin;
    private String ownerToken;
    private String renterAToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        rateLimitingFilter.clearBuckets();
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        owner = ensureUser("i-owner@test.com", "Owner Farmer", Role.FARMER, "+919800000001");
        renterA = ensureUser("i-renter-a@test.com", "Renter A", Role.FARMER, "+919800000002");
        renterB = ensureUser("i-renter-b@test.com", "Renter B", Role.FARMER, "+919800000003");
        admin = ensureUser("i-admin@test.com", "Mod Admin", Role.ADMIN, "+919800000099");

        ownerToken = jwtService.generateToken(owner.getEmail(), owner.getRole().name());
        renterAToken = jwtService.generateToken(renterA.getEmail(), renterA.getRole().name());
        adminToken = jwtService.generateToken(admin.getEmail(), admin.getRole().name());
    }

    private User ensureUser(String email, String name, Role role, String phone) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User u = new User(name, email, passwordEncoder.encode("Pass1234!"), role);
            u.setPhone(phone);
            return userRepository.save(u);
        });
    }

    @Test
    void preventsSelfBookingProtectsPhoneUntilAcceptedEnforcesStateMachineAndRbac() throws Exception {
        // 1. Owner creates tractor listing
        EquipmentRequest req = new EquipmentRequest();
        req.setTitle("Mahindra 575 Tractor");
        req.setEquipmentType("TRACTOR");
        req.setHourlyRateInr(700.0);
        req.setDistrict("Karimnagar");
        req.setVillage("Huzurabad");
        req.setLatitude(18.2089);
        req.setLongitude(79.4139);
        EquipmentListingDto listing = equipmentService.createListing(owner, req);

        // 2. Listing search excludes owner phone and computes Haversine distance
        List<EquipmentListingDto> found = equipmentService.searchListings("Karimnagar", "TRACTOR", null, 18.4386, 79.1288);
        assertFalse(found.isEmpty());
        assertNotNull(found.get(0).getDistanceKm());
        assertTrue(found.get(0).getDistanceKm() > 10.0);

        // 3. No self-booking
        mockMvc.perform(post("/api/equipment/" + listing.getId() + "/book")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "startTime": "2027-02-15T08:00:00",
                                  "endTime": "2027-02-15T11:00:00",
                                  "pricingMode": "HOURLY"
                                }
                                """))
                .andExpect(status().isBadRequest());

        // 4. Renter A requests booking -> status REQUESTED -> phones HIDDEN
        String bookingJson = mockMvc.perform(post("/api/equipment/" + listing.getId() + "/book")
                        .header("Authorization", "Bearer " + renterAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "startTime": "2027-02-15T08:00:00",
                                  "endTime": "2027-02-15T11:00:00",
                                  "pricingMode": "HOURLY"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REQUESTED"))
                .andExpect(jsonPath("$.estimatedCostInr").value(2100.0))
                .andExpect(jsonPath("$.ownerPhone").doesNotExist())
                .andExpect(jsonPath("$.renterPhone").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        Long bookingId = Long.valueOf(bookingJson.replaceAll(".*\"id\":([0-9]+).*", "$1"));

        // 5. IDOR: Renter A cannot ACCEPT their own booking
        mockMvc.perform(post("/api/equipment/bookings/" + bookingId + "/respond")
                        .header("Authorization", "Bearer " + renterAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"ACCEPT\"}"))
                .andExpect(status().isForbidden());

        // 6. Owner ACCEPTS -> phones NOW revealed to participant
        mockMvc.perform(post("/api/equipment/bookings/" + bookingId + "/respond")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"ACCEPT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.ownerPhone").value("+919800000001"))
                .andExpect(jsonPath("$.renterPhone").value("+919800000002"));

        // 7. Complete -> Rate 5 stars
        mockMvc.perform(post("/api/equipment/bookings/" + bookingId + "/respond")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"COMPLETE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(post("/api/equipment/bookings/" + bookingId + "/rate")
                        .header("Authorization", "Bearer " + renterAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"note\":\"On time and great operator!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value(5));
    }

    @Test
    void concurrentOverlappingBookingAcceptsAllowOnlyOneWinnerUnderDbLock() throws Exception {
        EquipmentRequest req = new EquipmentRequest();
        req.setTitle("Sprayer Drone");
        req.setEquipmentType("SPRAYER_DRONE");
        req.setHourlyRateInr(1200.0);
        req.setDistrict("Warangal");
        req.setVillage("Parkal");
        EquipmentListingDto listing = equipmentService.createListing(owner, req);

        BookingCreateRequest bReq1 = new BookingCreateRequest();
        bReq1.setStartTime(LocalDateTime.of(2027, 2, 20, 7, 0));
        bReq1.setEndTime(LocalDateTime.of(2027, 2, 20, 10, 0));
        BookingDto b1 = equipmentService.requestBooking(renterA, listing.getId(), bReq1);

        BookingCreateRequest bReq2 = new BookingCreateRequest();
        bReq2.setStartTime(LocalDateTime.of(2027, 2, 20, 8, 0));
        bReq2.setEndTime(LocalDateTime.of(2027, 2, 20, 11, 0));
        BookingDto b2 = equipmentService.requestBooking(renterB, listing.getId(), bReq2);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger(0);
        AtomicInteger conflicts = new AtomicInteger(0);

        Callable<Void> task1 = () -> {
            ready.countDown();
            go.await(5, TimeUnit.SECONDS);
            try {
                equipmentService.respondToBooking(owner, b1.getId(), "ACCEPT");
                successes.incrementAndGet();
            } catch (IllegalStateException ex) {
                conflicts.incrementAndGet();
            }
            return null;
        };
        Callable<Void> task2 = () -> {
            ready.countDown();
            go.await(5, TimeUnit.SECONDS);
            try {
                equipmentService.respondToBooking(owner, b2.getId(), "ACCEPT");
                successes.incrementAndGet();
            } catch (IllegalStateException ex) {
                conflicts.incrementAndGet();
            }
            return null;
        };

        Future<Void> f1 = pool.submit(task1);
        Future<Void> f2 = pool.submit(task2);
        assertTrue(ready.await(5, TimeUnit.SECONDS));
        go.countDown();
        f1.get(10, TimeUnit.SECONDS);
        f2.get(10, TimeUnit.SECONDS);
        pool.shutdownNow();

        assertEquals(1, successes.get(), "Exactly ONE overlapping booking accept must succeed");
        assertEquals(1, conflicts.get(), "Exactly ONE overlapping booking accept must be rejected as conflict");
    }

    @Test
    void moderationHideAndUserBanEnforceAuditAndBlockActions() throws Exception {
        EquipmentRequest req = new EquipmentRequest();
        req.setTitle("Suspicious Harvester");
        req.setEquipmentType("HARVESTER");
        req.setHourlyRateInr(2000.0);
        req.setDistrict("Siddipet");
        req.setVillage("Gajwel");
        EquipmentListingDto listing = equipmentService.createListing(owner, req);

        mockMvc.perform(post("/api/equipment/" + listing.getId() + "/report")
                        .header("Authorization", "Bearer " + renterAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Misleading pricing\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reported").value(true));

        // Farmer cannot access admin moderation
        mockMvc.perform(get("/api/admin/moderation/reports")
                        .header("Authorization", "Bearer " + renterAToken))
                .andExpect(status().isForbidden());

        // Admin hides listing & bans owner
        mockMvc.perform(post("/api/admin/moderation/equipment/" + listing.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"HIDDEN\",\"adminNote\":\"Verified complaint\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moderationStatus").value("HIDDEN"));

        assertTrue(equipmentService.searchListings("Siddipet", null, null, null, null).isEmpty());

        mockMvc.perform(post("/api/admin/moderation/ban/" + owner.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Repeated policy violation\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.banned").value(true));

        // Banned user blocked from creating new listings
        mockMvc.perform(post("/api/equipment")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"New Tractor\",\"equipmentType\":\"TRACTOR\",\"hourlyRateInr\":500,\"district\":\"Siddipet\",\"village\":\"Gajwel\"}"))
                .andExpect(status().isForbidden());

        equipmentService.unbanUser(owner.getId());
    }

    @Test
    void harvestPoolMatchesWithin3DaysAndSplitsTransportCostProportionally() {
        HarvestPoolCreateRequest req = new HarvestPoolCreateRequest();
        req.setCrop("Paddy");
        req.setMarketName("Warangal Enumamula Mandi");
        req.setDistrict("Warangal");
        req.setVillage("Parkal");
        req.setDispatchDate(java.time.LocalDate.of(2027, 3, 10));
        req.setVehicleType("DCM Truck (4 Ton)");
        req.setTruckCapacityKg(4000.0);
        req.setTotalTransportCostInr(6000.0);
        req.setInitialWeightKg(1000.0);

        HarvestPoolDto created = harvestPoolService.createPool(owner, req);
        assertEquals(6000.0, created.getMembers().get(0).getEstimatedShareInr());

        // Search within ±3 days finds pool; 5 days away does not
        assertEquals(1, harvestPoolService.searchMatchingPools("Warangal", "Enumamula", java.time.LocalDate.of(2027, 3, 12)).size());
        assertEquals(0, harvestPoolService.searchMatchingPools("Warangal", "Enumamula", java.time.LocalDate.of(2027, 3, 15)).size());

        // Joiner adds 2000 kg -> total 3000 kg -> 1/3 (INR 2000) & 2/3 (INR 4000)
        HarvestPoolDto joined = harvestPoolService.joinPool(renterA, created.getId(), 2000.0);
        assertEquals(3000.0, joined.getCommittedWeightKg());
        assertEquals(2000.0, joined.getMembers().get(0).getEstimatedShareInr());
        assertEquals(4000.0, joined.getMembers().get(1).getEstimatedShareInr());
    }
}
