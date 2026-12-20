package com.agrinexus;

import com.agrinexus.dto.PhaseHDtos.SchemeMatchDto;
import com.agrinexus.entity.*;
import com.agrinexus.repository.*;
import com.agrinexus.service.SchemeEligibilityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class SchemeEligibilityServiceTests {

    private SchemeEligibilityService service;
    private final LocalDate today = LocalDate.of(2027, 2, 10);

    @BeforeEach
    void setUp() {
        service = new SchemeEligibilityService(
                mock(SchemeRepository.class),
                mock(FarmerProfileRepository.class),
                mock(FarmRepository.class),
                mock(CropRepository.class)
        );
    }

    private Scheme baseScheme() {
        Scheme s = new Scheme();
        s.setId(1L);
        s.setCode("TEST-1");
        s.setName("Test Scheme");
        s.setState("ALL");
        s.setStatus("ACTIVE");
        s.setOfficialUrl("https://agricoop.gov.in/");
        s.setSourceNote("Official notice");
        s.setBenefitSummary("Direct benefit");
        s.setIsSample(false);
        return s;
    }

    private FarmerProfile baseProfile(String state, String district, Double acres, String prefCrops) {
        FarmerProfile p = new FarmerProfile();
        p.setState(state);
        p.setDistrict(district);
        p.setLandArea(acres);
        p.setPreferredCrops(prefCrops);
        return p;
    }

    private Crop crop(String name, String season) {
        Crop c = new Crop();
        c.setCropName(name);
        c.setSeason(season);
        return c;
    }

    @Test void t01_allWildcardActiveSchemeMatchesFullProfile() {
        SchemeMatchDto r = service.evaluateEligibility(baseScheme(), baseProfile("Telangana", "Warangal", 3.0, "Rice"), List.of(), List.of(), today, "en");
        assertTrue(r.isEligible());
        assertEquals("ELIGIBLE", r.getMatchState());
    }

    @Test void t02_stateExactMatchCaseInsensitive() {
        Scheme s = baseScheme(); s.setState("Telangana");
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("telangana", null, 2.0, ""), List.of(), List.of(), today, "en");
        assertTrue(r.isEligible());
    }

    @Test void t03_stateMismatchIneligible() {
        Scheme s = baseScheme(); s.setState("Telangana");
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Maharashtra", "Pune", 2.0, ""), List.of(), List.of(), today, "en");
        assertFalse(r.isEligible());
        assertEquals("INELIGIBLE", r.getMatchState());
    }

    @Test void t04_missingStateMarksNeedsProfile() {
        Scheme s = baseScheme(); s.setState("Telangana");
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile(null, null, 2.0, ""), List.of(), List.of(), today, "en");
        assertFalse(r.isEligible());
        assertEquals("NEEDS_PROFILE", r.getMatchState());
        assertTrue(r.getMissingFields().contains("state"));
    }

    @Test void t05_districtExactMatch() {
        Scheme s = baseScheme(); s.setState("Telangana"); s.setDistrict("Karimnagar");
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", "Karimnagar", 2.0, ""), List.of(), List.of(), today, "en");
        assertTrue(r.isEligible());
    }

    @Test void t06_districtMismatchIneligible() {
        Scheme s = baseScheme(); s.setState("Telangana"); s.setDistrict("Karimnagar");
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", "Warangal", 2.0, ""), List.of(), List.of(), today, "en");
        assertFalse(r.isEligible());
        assertEquals("INELIGIBLE", r.getMatchState());
    }

    @Test void t07_missingDistrictMarksNeedsProfile() {
        Scheme s = baseScheme(); s.setState("Telangana"); s.setDistrict("Karimnagar");
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", "", 2.0, ""), List.of(), List.of(), today, "en");
        assertEquals("NEEDS_PROFILE", r.getMatchState());
        assertTrue(r.getMissingFields().contains("district"));
    }

    @Test void t08_minLandAcresBelowIneligible() {
        Scheme s = baseScheme(); s.setMinLandAcres(2.0);
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", null, 1.5, ""), List.of(), List.of(), today, "en");
        assertEquals("INELIGIBLE", r.getMatchState());
    }

    @Test void t09_maxLandAcresExceededIneligible() {
        Scheme s = baseScheme(); s.setMaxLandAcres(5.0);
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", null, 6.0, ""), List.of(), List.of(), today, "en");
        assertEquals("INELIGIBLE", r.getMatchState());
    }

    @Test void t10_missingLandAcresNeedsProfile() {
        Scheme s = baseScheme(); s.setMaxLandAcres(5.0);
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", null, null, ""), List.of(), List.of(), today, "en");
        assertEquals("NEEDS_PROFILE", r.getMatchState());
        assertTrue(r.getMissingFields().contains("landArea"));
    }

    @Test void t11_multiFarmAreasSummedForLandThreshold() {
        Scheme s = baseScheme(); s.setMinLandAcres(5.0); s.setMaxLandAcres(8.0);
        Farm f1 = new Farm("North", "Warangal", 3.5, "Loamy", "Drip", null);
        Farm f2 = new Farm("South", "Warangal", 2.5, "Black", "Drip", null);
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", null, null, ""), List.of(f1, f2), List.of(), today, "en");
        assertTrue(r.isEligible());
    }

    @Test void t12_multiFarmSumExceedingCapRejectsCorrectly() {
        Scheme s = baseScheme(); s.setMaxLandAcres(5.0);
        Farm f1 = new Farm("North", "Warangal", 3.5, "Loamy", "Drip", null);
        Farm f2 = new Farm("South", "Warangal", 2.5, "Black", "Drip", null);
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", null, null, ""), List.of(f1, f2), List.of(), today, "en");
        assertEquals("INELIGIBLE", r.getMatchState());
    }

    @Test void t13_marginalFarmerCategoryUnderLimitEligible() {
        Scheme s = baseScheme(); s.setFarmerCategory("MARGINAL");
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", null, 2.5, ""), List.of(), List.of(), today, "en");
        assertTrue(r.isEligible());
    }

    @Test void t14_marginalFarmerCategoryAboveLimitIneligible() {
        Scheme s = baseScheme(); s.setFarmerCategory("MARGINAL");
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", null, 3.0, ""), List.of(), List.of(), today, "en");
        assertEquals("INELIGIBLE", r.getMatchState());
    }

    @Test void t15_smallFarmerCategoryWithin5AcresEligible() {
        Scheme s = baseScheme(); s.setFarmerCategory("SMALL");
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", null, 4.9, ""), List.of(), List.of(), today, "en");
        assertTrue(r.isEligible());
    }

    @Test void t16_cropMatchesPlantedCropList() {
        Scheme s = baseScheme(); s.setCrop("Rice, Cotton");
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", null, 2.0, ""), List.of(), List.of(crop("Cotton", "Kharif")), today, "en");
        assertTrue(r.isEligible());
    }

    @Test void t17_cropMatchesPreferredCropsWhenNoPlantedCropsExist() {
        Scheme s = baseScheme(); s.setCrop("Tomato");
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", null, 2.0, "Rice, Tomato"), List.of(), List.of(), today, "en");
        assertTrue(r.isEligible());
    }

    @Test void t18_cropMismatchIneligible() {
        Scheme s = baseScheme(); s.setCrop("Cotton");
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", null, 2.0, ""), List.of(), List.of(crop("Wheat", "Rabi")), today, "en");
        assertEquals("INELIGIBLE", r.getMatchState());
    }

    @Test void t19_missingCropsNeedsProfile() {
        Scheme s = baseScheme(); s.setCrop("Cotton");
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", null, 2.0, ""), List.of(), List.of(), today, "en");
        assertEquals("NEEDS_PROFILE", r.getMatchState());
        assertTrue(r.getMissingFields().contains("crops"));
    }

    @Test void t20_seasonMatchFromCrops() {
        Scheme s = baseScheme(); s.setSeason("Kharif");
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", null, 2.0, ""), List.of(), List.of(crop("Rice", "Kharif")), today, "en");
        assertTrue(r.isEligible());
    }

    @Test void t21_seasonMismatchIneligible() {
        Scheme s = baseScheme(); s.setSeason("Rabi");
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", null, 2.0, ""), List.of(), List.of(crop("Rice", "Kharif")), today, "en");
        assertEquals("INELIGIBLE", r.getMatchState());
    }

    @Test void t22_retiredStatusExcluded() {
        Scheme s = baseScheme(); s.setStatus("RETIRED");
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", null, 2.0, ""), List.of(), List.of(), today, "en");
        assertEquals("INELIGIBLE", r.getMatchState());
    }

    @Test void t23_expiredDeadlineExcluded() {
        Scheme s = baseScheme(); s.setDeadlineDate(today.minusDays(1));
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", null, 2.0, ""), List.of(), List.of(), today, "en");
        assertEquals("INELIGIBLE", r.getMatchState());
    }

    @Test void t24_threeDayDeadlineMarksUrgencyRed() {
        Scheme s = baseScheme(); s.setDeadlineDate(today.plusDays(3));
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", null, 2.0, ""), List.of(), List.of(), today, "hi");
        assertEquals("RED", r.getUrgency());
        assertTrue(r.getUrgencyLabel().contains("तत्काल"));
    }

    @Test void t25_tenDayDeadlineMarksUrgencyYellow() {
        Scheme s = baseScheme(); s.setDeadlineDate(today.plusDays(10));
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", null, 2.0, ""), List.of(), List.of(), today, "te");
        assertEquals("YELLOW", r.getUrgency());
        assertTrue(r.getUrgencyLabel().contains("10"));
    }

    @Test void t26_noDeadlineStillEligibleAndGreen() {
        Scheme s = baseScheme(); s.setDeadlineDate(null);
        SchemeMatchDto r = service.evaluateEligibility(s, baseProfile("Telangana", null, 2.0, ""), List.of(), List.of(), today, "en");
        assertTrue(r.isEligible());
        assertEquals("GREEN", r.getUrgency());
        assertTrue(r.getUrgencyLabel().contains("verify deadline"));
    }
}
