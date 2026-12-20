package com.agrinexus;

import com.agrinexus.config.SprayWindowProperties;
import com.agrinexus.dto.SprayWindowResponse;
import com.agrinexus.entity.Farm;
import com.agrinexus.entity.Role;
import com.agrinexus.entity.User;
import com.agrinexus.service.FarmService;
import com.agrinexus.service.LocalizationService;
import com.agrinexus.service.OpenMeteoClient;
import com.agrinexus.service.OpenMeteoClient.HourlyForecastPoint;
import com.agrinexus.service.SprayWindowService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SprayWindowServiceTests {

    private OpenMeteoClient openMeteoClient;
    private FarmService farmService;
    private SprayWindowService sprayWindowService;

    @BeforeEach
    void setUp() {
        openMeteoClient = mock(OpenMeteoClient.class);
        farmService = mock(FarmService.class);
        sprayWindowService = new SprayWindowService(
                openMeteoClient,
                farmService,
                new LocalizationService(),
                new SprayWindowProperties()
        );
    }

    @Test
    void calmMorningHoursScoreGreenWhileTomorrowRainMarksTomorrowRedAndGivesSafeWindow() {
        LocalDateTime base = LocalDateTime.of(2027, 2, 10, 6, 0);
        List<HourlyForecastPoint> points = new ArrayList<>();
        for (int i = 0; i < 72; i++) {
            LocalDateTime t = base.plusHours(i);
            boolean isTomorrowRain = (t.getDayOfMonth() == 11 && t.getHour() >= 9 && t.getHour() <= 17);
            points.add(new HourlyForecastPoint(
                    t.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                    24.0,
                    65.0,
                    isTomorrowRain ? 4.5 : 0.0,
                    isTomorrowRain ? 85 : 10,
                    7.0,
                    isTomorrowRain ? 63 : 1
            ));
        }

        SprayWindowResponse res = sprayWindowService.evaluateHourlyWindows(points, "Tomato", "en", base, false);

        assertEquals("GREEN", res.getCurrentStatus());
        assertEquals("check-circle", res.getCurrentIcon());
        assertFalse(res.getRecommendedWindows().isEmpty());
        assertEquals(72, res.getHourlySlots().size());
        assertTrue(res.getRainTomorrowAnswer().contains("Rain is expected tomorrow"));
        assertTrue(res.getDisclaimer().toLowerCase().contains("no chemical names"));

        // Slots just before heavy rain tomorrow (within washout lookahead) should also turn RED
        SprayWindowResponse.HourlySlot washoutRiskSlot = res.getHourlySlots().stream()
                .filter(s -> s.getTimeIso().startsWith("2027-02-11T06:00"))
                .findFirst()
                .orElseThrow();
        assertEquals("RED", washoutRiskSlot.getStatus());
        assertEquals("ban", washoutRiskSlot.getIcon());
    }

    @Test
    void highWindMarksSlotRedInAllLanguages() {
        LocalDateTime base = LocalDateTime.of(2027, 2, 10, 7, 0);
        List<HourlyForecastPoint> points = List.of(
                new HourlyForecastPoint("2027-02-10T07:00", 26.0, 58.0, 0.0, 5, 22.0, 2),
                new HourlyForecastPoint("2027-02-10T08:00", 27.0, 58.0, 0.0, 5, 19.0, 2)
        );

        SprayWindowResponse hi = sprayWindowService.evaluateHourlyWindows(points, "Rice", "hi", base, false);
        SprayWindowResponse te = sprayWindowService.evaluateHourlyWindows(points, "Rice", "te", base, false);

        assertEquals("RED", hi.getCurrentStatus());
        assertEquals("बचें / न छिड़कें", hi.getCurrentStatusLabel());
        assertTrue(hi.getHourlySlots().get(0).getReasons().get(0).contains("तेज़ हवा"));

        assertEquals("RED", te.getCurrentStatus());
        assertEquals("పిచికారీ వద్దు", te.getCurrentStatusLabel());
        assertTrue(te.getHourlySlots().get(0).getReasons().get(0).contains("బలమైన గాలి"));
    }

    @Test
    void heatOrExtremeLowHumidityMarksCautionOrRed() {
        LocalDateTime base = LocalDateTime.of(2027, 2, 10, 12, 0);
        List<HourlyForecastPoint> points = List.of(
                new HourlyForecastPoint("2027-02-10T12:00", 38.0, 28.0, 0.0, 0, 8.0, 0),
                new HourlyForecastPoint("2027-02-10T13:00", 29.0, 25.0, 0.0, 0, 12.0, 0)
        );

        SprayWindowResponse res = sprayWindowService.evaluateHourlyWindows(points, "Cotton", "en", base, false);
        assertEquals("RED", res.getHourlySlots().get(0).getStatus());
        assertEquals("YELLOW", res.getHourlySlots().get(1).getStatus());
        assertEquals("alert-triangle", res.getHourlySlots().get(1).getIcon());
    }

    @Test
    void fallsBackGracefullyWhenOpenMeteoFails() {
        User farmer = new User("Raju", "raju@test.com", "pw", Role.FARMER);
        farmer.setId(5L);
        Farm farm = new Farm("East Field", "Warangal", 2.0, "Loamy", "Drip", farmer);
        farm.setId(12L);
        farm.setLatitude(17.9689);
        farm.setLongitude(79.5941);

        when(farmService.getFarmByIdAndUser(12L, farmer)).thenReturn(farm);
        when(openMeteoClient.fetchHourlyForecast(17.9689, 79.5941)).thenThrow(new RuntimeException("Open-Meteo timeout"));

        SprayWindowResponse res = sprayWindowService.getSprayWindowForUser(farmer, 12L, "Cotton", "en");

        assertTrue(res.isFallbackUsed());
        assertEquals("FALLBACK_BASELINE", res.getSource());
        assertEquals(72, res.getHourlySlots().size());
        assertNotNull(res.getSummary());
    }
}
