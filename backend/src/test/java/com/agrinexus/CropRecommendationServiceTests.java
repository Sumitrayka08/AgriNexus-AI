package com.agrinexus;

import com.agrinexus.dto.CropRecommendationRequest;
import com.agrinexus.dto.CropRecommendationResponse;
import com.agrinexus.entity.CropRecommendation;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.repository.CropRecommendationRepository;
import com.agrinexus.service.CropRecommendationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CropRecommendationServiceTests {

    @Mock
    private CropRecommendationRepository cropRecommendationRepository;

    private CropRecommendationService service;
    private User farmer;

    @BeforeEach
    void setUp() {
        service = new CropRecommendationService(cropRecommendationRepository);
        farmer = new User("Farmer Test", "crop-farmer@test.com", "encoded", Role.FARMER);
        farmer.setId(1L);
    }

    private void stubSaveReturnsEntityWithId(long id) {
        when(cropRecommendationRepository.save(any(CropRecommendation.class)))
                .thenAnswer(invocation -> {
                    CropRecommendation saved = invocation.getArgument(0);
                    saved.setId(id);
                    return saved;
                });
    }

    private CropRecommendationRequest buildRequest(
            double n, double p, double k, double temp, double humidity, double ph, double rainfall) {
        CropRecommendationRequest req = new CropRecommendationRequest();
        req.setSoilType("Alluvial");
        req.setNitrogen(n);
        req.setPhosphorus(p);
        req.setPotassium(k);
        req.setTemperature(temp);
        req.setHumidity(humidity);
        req.setPh(ph);
        req.setRainfall(rainfall);
        req.setLocation("Punjab");
        req.setSeason("Kharif");
        return req;
    }

    @Test
    void recommendsRiceForHighRainfallAndHumidity() {
        stubSaveReturnsEntityWithId(10L);
        CropRecommendationResponse res = service.processRecommendation(
                farmer, buildRequest(80, 40, 40, 28, 82, 6.5, 220));

        assertEquals(10L, res.getId());
        assertEquals("Rice", res.getRecommendedCrop());
        assertEquals("AGRONOMIC_RULE_ENGINE", res.getMethodUsed());
        assertTrue(res.getConfidenceScore() >= 90.0);
        verify(cropRecommendationRepository).save(any(CropRecommendation.class));
    }

    @Test
    void recommendsWheatForCoolModerateClimate() {
        stubSaveReturnsEntityWithId(11L);
        CropRecommendationResponse res = service.processRecommendation(
                farmer, buildRequest(90, 45, 40, 18, 60, 6.8, 70));

        assertEquals("Wheat", res.getRecommendedCrop());
        assertTrue(res.getConfidenceScore() >= 90.0);
    }

    @Test
    void recommendsMaizeCottonChickpeaWatermelonAndFallback() {
        stubSaveReturnsEntityWithId(12L);
        assertEquals("Maize (Corn)", service.processRecommendation(
                farmer, buildRequest(70, 40, 40, 29, 65, 6.5, 130)).getRecommendedCrop());

        assertEquals("Cotton", service.processRecommendation(
                farmer, buildRequest(40, 25, 45, 32, 55, 7.2, 80)).getRecommendedCrop());

        assertEquals("Chickpea (Gram)", service.processRecommendation(
                farmer, buildRequest(30, 50, 25, 22, 50, 7.0, 25)).getRecommendedCrop());

        assertEquals("Watermelon", service.processRecommendation(
                farmer, buildRequest(20, 20, 20, 30, 55, 6.5, 30)).getRecommendedCrop());

        assertEquals("Sorghum / Pearl Millet", service.processRecommendation(
                farmer, buildRequest(15, 15, 15, 40, 30, 8.6, 15)).getRecommendedCrop());
    }

    @Test
    void returnsRecommendationHistoryForUser() {
        CropRecommendation rec = new CropRecommendation();
        rec.setId(5L);
        rec.setRecommendedCrop("Wheat");
        when(cropRecommendationRepository.findByUser(farmer)).thenReturn(List.of(rec));

        List<CropRecommendation> history = service.getRecommendations(farmer);
        assertEquals(1, history.size());
        assertEquals("Wheat", history.get(0).getRecommendedCrop());
    }
}
